package com.gdx.game.quest;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.List;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Window;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Json;
import com.gdx.game.entities.EntityFactory;
import com.gdx.game.manager.ResourceManager;
import com.gdx.game.map.MapManager;
import com.gdx.game.profile.ProfileManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.gdx.game.entities.EntityConfig;


import java.util.ArrayList;

public class QuestUI extends Window {
    private static final Logger LOGGER = LoggerFactory.getLogger(QuestUI.class);

    public static final String RETURN_QUEST   = "conversations/return_quest.json";
    public static final String FINISHED_QUEST = "conversations/quest_finished.json";

    private final ResourceManager resourceManager;   // 인스턴스 보관

    private List listQuests;
    private List listTasks;
    private Json json;
    private Array<QuestGraph> quests;

    // ResourceManager를 생성자에서 받도록 변경
    public QuestUI(ResourceManager resourceManager) {
        super("Quest Log", ResourceManager.skin);
        this.resourceManager = resourceManager;

        json = new Json();
        quests = new Array<>();

        // 한글 LabelStyle
        Label.LabelStyle labelStyle = new Label.LabelStyle(
                ResourceManager.skin.get(Label.LabelStyle.class));
        labelStyle.font = this.resourceManager.koreanFont;

        // 한글 ListStyle
        List.ListStyle listStyle = new List.ListStyle(
                this.resourceManager.koreanFont,
                ResourceManager.skin.getColor("white"),
                ResourceManager.skin.getColor("white"),
                ResourceManager.skin.getDrawable("default-round")
        );

        // 라벨을 한글로 + 한글 폰트 적용
        Label questLabel = new Label("퀘스트 목록:", labelStyle);
        Label tasksLabel = new Label("퀘스트 상세:", labelStyle);

        // 퀘스트 리스트
        listQuests = new List<QuestGraph>(listStyle);
        ScrollPane scrollPane = new ScrollPane(listQuests, ResourceManager.skin);
        scrollPane.setOverscroll(false, false);
        scrollPane.setFadeScrollBars(false);
        scrollPane.setForceScroll(true, false);

        // 태스크 리스트
        listTasks = new List<QuestTask>(listStyle);
        ScrollPane scrollPaneTasks = new ScrollPane(listTasks, ResourceManager.skin);
        scrollPaneTasks.setOverscroll(false, false);
        scrollPaneTasks.setFadeScrollBars(false);
        scrollPaneTasks.setForceScroll(true, false);

        // 레이아웃
        this.add(questLabel).align(Align.left);
        this.add(tasksLabel).align(Align.left);
        this.row();
        this.defaults().expand().fill();
        this.add(scrollPane).padRight(15);
        this.add(scrollPaneTasks).padLeft(5);

        this.pack();

        // 타이틀도 한글 폰트 + 한글 텍스트
        Label.LabelStyle titleStyle = new Label.LabelStyle(this.getTitleLabel().getStyle());
        titleStyle.font = this.resourceManager.koreanFont;
        this.getTitleLabel().setStyle(titleStyle);
        this.getTitleLabel().setText("퀘스트 로그");

        // Listeners
        listQuests.addListener(new ClickListener() {
            @Override
            public void clicked(InputEvent event, float x, float y) {
                QuestGraph quest = (QuestGraph) listQuests.getSelected();
                if (quest == null) {
                    return;
                }
                populateQuestTaskDialog(quest);
            }
        });
    }

    public void questTaskComplete(String questID, String questTaskID) {
        for (QuestGraph questGraph : quests) {
            if (questGraph.getQuestID().equalsIgnoreCase(questID)) {
                if (questGraph.isQuestTaskAvailable(questTaskID)) {
                    questGraph.setQuestTaskComplete(questTaskID);
                } else {
                    return;
                }
            }
        }
    }

    public QuestGraph loadQuest(String questConfigPath) {
        if (questConfigPath.isEmpty() || !Gdx.files.internal(questConfigPath).exists()) {
            LOGGER.debug("Quest file does not exist!");
            return null;
        }

        QuestGraph graph = json.fromJson(QuestGraph.class, Gdx.files.internal(questConfigPath));
        if (doesQuestExist(graph.getQuestID())) {
            return null;
        }

        clearDialog();
        quests.add(graph);
        updateQuestItemList();
        return graph;
    }

    public QuestGraph removeQuest(QuestGraph graph) {
        if (doesQuestExist(graph.getQuestID())) {
            clearDialog();
            quests.removeValue(graph, true);
            updateQuestItemList();
        }
        return graph;
    }

    public boolean isQuestReadyForReturn(String questID) {
        if (questID == null || questID.isEmpty()) {
            LOGGER.debug("Quest ID not valid");
            return false;
        }

        QuestGraph graph = getQuestByID(questID);
        if (graph == null) {
            LOGGER.debug("QuestGraph not found for ID: {}", questID);
            return false;
        }

        // 모든 태스크 완료 상태로 설정
        for (QuestTask task : graph.getAllQuestTasks()) {
            task.setTaskComplete();
        }

        // 퀘스트 완료 처리 로직
        graph.setQuestComplete(true);

        // 완료 대화 호출 (ConversationUI는 반드시 초기화되어 있어야 함)
        if (resourceManager.getConversationUI() != null) {
            if (FINISHED_QUEST != null && !FINISHED_QUEST.isEmpty()) {
                // Enum에 존재하는지 확인
                try {
                    EntityFactory.EntityName.valueOf(FINISHED_QUEST);

                    EntityConfig finishedQuestEntityConfig = new EntityConfig();
                    finishedQuestEntityConfig.setConversationConfigPath(FINISHED_QUEST);
                    resourceManager.getConversationUI().loadConversation(finishedQuestEntityConfig);
                } catch (IllegalArgumentException e) {
                    LOGGER.error("FINISHED_QUEST '{}' does not match any EntityName Enum!", FINISHED_QUEST);
                }
            } else {
                LOGGER.error("FINISHED_QUEST is null or empty!");
            }
        } else {
            LOGGER.error("ConversationUI is not initialized!");
        }

        // UI 리스트 갱신
        updateQuestItemList();

        return true;
    }




    public QuestGraph getQuestByID(String questGraphID) {
        for (QuestGraph questGraph : quests) {
            if (questGraph.getQuestID().equalsIgnoreCase(questGraphID)) {
                return questGraph;
            }
        }
        return null;
    }

    public boolean doesQuestExist(String questGraphID) {
        for (QuestGraph questGraph : quests) {
            if (questGraph.getQuestID().equalsIgnoreCase(questGraphID)) {
                return true;
            }
        }
        return false;
    }

    public Array<QuestGraph> getQuests() {
        return quests;
    }

    public void setQuests(Array<QuestGraph> quests) {
        this.quests = quests;
        updateQuestItemList();
    }

    public void updateQuestItemList() {
        clearDialog();
        listQuests.setItems(quests);
        listQuests.setSelectedIndex(-1);
    }

    private void clearDialog() {
        listQuests.clearItems();
        listTasks.clearItems();
    }

    private void populateQuestTaskDialog(QuestGraph graph) {
        listTasks.clearItems();

        ArrayList<QuestTask> tasks = graph.getAllQuestTasks();
        if (tasks == null) {
            return;
        }
        listTasks.setItems(tasks.toArray());
        listTasks.setSelectedIndex(-1);
    }

    public void initQuests(MapManager mapMgr) {
        mapMgr.clearAllMapQuestEntities();

        for (QuestGraph quest : quests) {
            if (!quest.isQuestComplete()) {
                quest.init(mapMgr);
            }
        }
        ProfileManager.getInstance().setProperty("playerQuests", quests);
    }

    public void updateQuests(MapManager mapMgr) {
        for (QuestGraph quest : quests) {
            if (!quest.isQuestComplete()) {
                quest.update(mapMgr);
            }
        }
        ProfileManager.getInstance().setProperty("playerQuests", quests);
    }
}
