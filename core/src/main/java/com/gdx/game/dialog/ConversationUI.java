package com.gdx.game.dialog;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.List;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.Window;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Json;
import com.gdx.game.entities.EntityConfig;
import com.gdx.game.entities.EntityFactory;
import com.gdx.game.manager.ResourceManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Random;

import static com.gdx.game.common.Constants.COURTESY_PHRASES_PATH;
import static com.gdx.game.common.Constants.FOE;

public class ConversationUI extends Window {
    private static final Logger LOGGER = LoggerFactory.getLogger(ConversationUI.class);

    private Label dialogText;
    private List listItems;
    private ConversationGraph graph;
    private String currentEntityID;

    private TextButton closeButton;

    private Json json;
    private Random random = new Random();

    private final ResourceManager resourceManager;

    public ConversationUI(ResourceManager resourceManager) {
        super("dialog", ResourceManager.skin);
        this.resourceManager = resourceManager;

        json = new Json();
        graph = new ConversationGraph();

        // 한글용 LabelStyle
        Label.LabelStyle dialogStyle = new Label.LabelStyle();
        dialogStyle.font = this.resourceManager.koreanFont;

        // 한글용 ListStyle
        List.ListStyle listStyle = new List.ListStyle();
        listStyle.font = this.resourceManager.koreanFont;
        listStyle.fontColorSelected = ResourceManager.skin.getColor("white");
        listStyle.fontColorUnselected = ResourceManager.skin.getColor("white");
        listStyle.selection = ResourceManager.skin.getDrawable("default-round");

        // create
        dialogText = new Label("No Conversation", dialogStyle);
        dialogText.setWrap(true);
        dialogText.setAlignment(Align.center);

        listItems = new List<ConversationChoice>(listStyle);

        closeButton = new TextButton("X", ResourceManager.skin);
        closeButton.setName("closeButton");

        ScrollPane scrollPane = new ScrollPane(listItems, ResourceManager.skin);
        scrollPane.setName("scrollPane");
        scrollPane.setOverscroll(false, false);
        scrollPane.setFadeScrollBars(false);
        scrollPane.setScrollingDisabled(true, false);
        scrollPane.setForceScroll(true, false);
        scrollPane.setScrollBarPositions(false, true);

        // layout
        this.add();
        this.add(closeButton);
        this.row();

        this.defaults().expand().fill();
        this.add(dialogText).pad(10, 10, 10, 10);
        this.row();
        this.add(scrollPane).pad(10,10,10,10);

        this.pack();

        // 타이틀 Label에도 한글 폰트 적용
        Label.LabelStyle titleStyle = new Label.LabelStyle(this.getTitleLabel().getStyle());
        titleStyle.font = this.resourceManager.koreanFont;
        this.getTitleLabel().setStyle(titleStyle);

        // Listeners
        listItems.addListener(new ClickListener() {
            @Override
            public void clicked (InputEvent event, float x, float y) {
                ConversationChoice choice = (ConversationChoice) listItems.getSelected();
                if (choice == null) {
                    return;
                }
                graph.notify(graph, choice.getConversationCommandEvent());
                populateConversationDialog(choice.getDestinationId());
            }
        });
    }

    public void setTitle(String title) {
        this.getTitleLabel().setText(title);
    }

    public TextButton getCloseButton() {
        return closeButton;
    }

    public String getCurrentEntityID() {
        return currentEntityID;
    }

    public void loadConversation(EntityConfig entityConfig) {
        Gdx.app.log("ConversationUI", "loadConversation called with id=" + entityConfig.getEntityID());

        String fullFilenamePath = entityConfig.getConversationConfigPath();
        this.getTitleLabel().setText("");

        clearDialog();

        if (FOE.equalsIgnoreCase(entityConfig.getEntityStatus())) {
            LOGGER.debug("The NPC is an Enemy");
            return;
        }

        if (fullFilenamePath.isEmpty() || !Gdx.files.internal(fullFilenamePath).exists()) {
            fullFilenamePath = COURTESY_PHRASES_PATH;
        }

        currentEntityID = entityConfig.getEntityID();

        EntityFactory.EntityName nameEnum = null;
        try {
            nameEnum = EntityFactory.EntityName.valueOf(currentEntityID);
        } catch (IllegalArgumentException e) {
            Gdx.app.log("ConversationUI",
                    "DisplayName lookup failed for " + currentEntityID + ": " + e.getMessage());
        }

        String nameToShow;
        if (nameEnum != null) {
            nameToShow = EntityFactory.getInstance().getDisplayName(nameEnum);
        } else {
            nameToShow = currentEntityID;
        }

        Gdx.app.log("ConversationUI", "Setting title to: " + nameToShow);
        this.getTitleLabel().setText(nameToShow);

        ConversationGraph graph = json.fromJson(ConversationGraph.class,
                Gdx.files.internal(fullFilenamePath));

        if (graph.getCurrentConversationID() == null) {
            int randomNumber = random.nextInt(graph.getConversations().size()) + 1;
            graph.setCurrentConversationID(String.valueOf(randomNumber));
        }

        setConversationGraph(graph);
    }

    public void loadResume(EntityConfig entityConfig, Array<String> drops) {
        String fullResumePath = entityConfig.getResumeConfigPath();
        String resume = fullResumePath
                .replace("<xp>", entityConfig.getEntityProperties()
                        .get(EntityConfig.EntityProperties.ENTITY_XP_REWARD.name()))
                .replace("<gold>", entityConfig.getEntityProperties()
                        .get(EntityConfig.EntityProperties.ENTITY_GP_REWARD.name()));
        if (!drops.isEmpty()) {
            String newLine = System.getProperty("line.separator");
            for (String drop : drops) {
                String dropResume = "획득 : " + drop;
                resume = resume.concat(newLine).concat(dropResume);
            }
        }
        this.getTitleLabel().setText("");

        clearDialog();

        currentEntityID = entityConfig.getEntityID();
        dialogText.setText(resume);
    }

    public void loadUpgradeClass(String playerClass) {
        clearDialog();
        String resume = "당신의 직업이 " + playerClass + "(으)로 업그레이드되었습니다!";
        dialogText.setText(resume);
        LOGGER.info("Class upgraded to {}", playerClass);
    }

    public void setConversationGraph(ConversationGraph graph) {
        if (this.graph != null) {
            this.graph.removeAllObservers();
        }
        this.graph = graph;
        populateConversationDialog(this.graph.getCurrentConversationID());
    }

    public ConversationGraph getCurrentConversationGraph() {
        return this.graph;
    }

    private void populateConversationDialog(String conversationID) {
        clearDialog();

        Conversation conversation = graph.getConversationByID(conversationID);
        if (conversation == null) {
            return;
        }
        graph.setCurrentConversation(conversationID);
        dialogText.setText(conversation.getDialog());
        ArrayList<ConversationChoice> choices = graph.getCurrentChoices();
        if (choices == null) {
            return;
        }
        listItems.setItems(choices.toArray());
        listItems.setSelectedIndex(-1);
    }

    private void clearDialog() {
        dialogText.setText("");
        listItems.clearItems();
    }
}
