package com.wurmonline.server.questions;

import com.wurmonline.server.Constants;
import com.wurmonline.server.creatures.Creature;
import com.wurmonline.server.creatures.CreatureTemplateIds;
import com.wurmonline.server.players.Player;
import mod.wurmunlimited.WurmObjectsFactory;
import mod.wurmunlimited.npcs.DestroyHandler;
import mod.wurmunlimited.npcs.FaceSetter;
import mod.wurmunlimited.npcs.ModelSetter;
import org.gotti.wurmunlimited.modloader.ReflectionUtil;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.sql.SQLException;
import java.util.List;
import java.util.Properties;

import static mod.wurmunlimited.Assert.*;
import static mod.wurmunlimited.npcs.ModelSetter.*;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.jupiter.api.Assertions.*;

public class CreatureCustomiserQuestionTests {
    private static final String dbName = "db.db";
    private static final ModelOption[] modelOptions = new ModelOption[] { ModelOption.HUMAN, ModelOption.TRADER, ModelOption.CUSTOM };
    private WurmObjectsFactory factory;
    private FaceSetter faceSetter;
    private ModelSetter modelSetter;
    private Player gm;
    private Creature creature;
    
    @BeforeEach
    void setUp() throws Exception {
        File file = new File("./sqlite/" + dbName);
        if (file.exists()) {
            //noinspection ResultOfMethodCallIgnored
            file.delete();
        }

        ReflectionUtil.<List<FaceSetter>>getPrivateField(null, FaceSetter.class.getDeclaredField("faceSetters")).clear();
        ReflectionUtil.<List<ModelSetter>>getPrivateField(null, ModelSetter.class.getDeclaredField("modelSetters")).clear();

        factory = new WurmObjectsFactory();
        
        faceSetter = new FaceSetter(Creature::isHuman, dbName);
        modelSetter = new ModelSetter(Creature::isHuman, dbName);
        
        gm = factory.createNewPlayer();
        gm.setPower((byte)2);
        creature = factory.createNewCreature(CreatureTemplateIds.HUMAN_CID);
    }

    @BeforeAll
    static void reset() {
        Constants.dbHost = ".";
        DestroyHandler.addListener(FaceSetter::onDestroy);
        DestroyHandler.addListener(ModelSetter::onDestroy);
    }


    @Test
    void testProperlyGetFace() throws SQLException {
        long face = 24680;
        faceSetter.setFaceFor(creature, face);
        modelSetter.setModelFor(creature, HUMAN_MODEL_NAME);

        new CreatureCustomiserQuestion(gm, creature, faceSetter, modelSetter, modelOptions).sendQuestion();
        assertThat(gm, receivedBMLContaining(face + "\";id=\"face\""));
    }

    @Test
    void testProperlyGetFaceIfNotHuman() throws SQLException {
        assert faceSetter.getFaceFor(creature) == null;
        modelSetter.setModelFor(creature, TRADER_MODEL_NAME);

        new CreatureCustomiserQuestion(gm, creature, faceSetter, modelSetter, modelOptions).sendQuestion();
        assertThat(gm, receivedBMLContaining("\"\";id=\"face\""));
    }

    @Test
    void testProperlyGetsModelTrader() throws SQLException {
        modelSetter.setModelFor(creature, TRADER_MODEL_NAME);

        new CreatureCustomiserQuestion(gm, creature, faceSetter, modelSetter, modelOptions).sendQuestion();
        assertThat(gm, receivedBMLContaining("id=\"trader\";text=\"Trader\";selected=\"true\""));
        assertThat(gm, receivedBMLContaining("text=\"\";id=\"custom_model\""));
    }

    @Test
    void testProperlyGetsModelHuman() throws SQLException {
        modelSetter.setModelFor(creature, HUMAN_MODEL_NAME);

        new CreatureCustomiserQuestion(gm, creature, faceSetter, modelSetter, modelOptions).sendQuestion();
        assertThat(gm, receivedBMLContaining("id=\"human\";text=\"Human\";selected=\"true\""));
        assertThat(gm, receivedBMLContaining("text=\"\";id=\"custom_model\""));
    }

    @Test
    void testProperlyGetsModel() throws SQLException {
        String model = "custom.model";
        modelSetter.setModelFor(creature, model);

        new CreatureCustomiserQuestion(gm, creature, faceSetter, modelSetter, modelOptions).sendQuestion();
        assertThat(gm, receivedBMLContaining("id=\"custom\";text=\"Custom\";selected=\"true\""));
        assertThat(gm, receivedBMLContaining(model + "\";id=\"custom_model\""));
    }

    // answer

    @Test
    void testCustomizeFaceSent() throws SQLException {
        modelSetter.setModelFor(creature, HUMAN_MODEL_NAME);
        long oldFace = 112358;
        faceSetter.setFaceFor(creature, oldFace);
        Properties properties = new Properties();
        properties.setProperty("face", "");
        properties.setProperty("model", "human");
        properties.setProperty("confirm", "true");
        new CreatureCustomiserQuestion(gm, creature, faceSetter, modelSetter, modelOptions).answer(properties);

        assertEquals(oldFace, (long)faceSetter.getFaceFor(creature));
        assertNotNull(factory.getCommunicator(gm).sendCustomizeFace);
        assertThat(gm, didNotReceiveMessageContaining("Invalid"));
    }

    @Test
    void testFaceChanged() throws SQLException {
        modelSetter.setModelFor(creature, HUMAN_MODEL_NAME);
        long newFace = 112358;
        faceSetter.setFaceFor(creature, newFace + 1);

        Properties properties = new Properties();
        properties.setProperty("face", Long.toString(newFace));
        properties.setProperty("model", "human");
        properties.setProperty("confirm", "true");
        new CreatureCustomiserQuestion(gm, creature, faceSetter, modelSetter, modelOptions).answer(properties);

        assertEquals(newFace, (long)faceSetter.getFaceFor(creature));
        assertNull(factory.getCommunicator(gm).sendCustomizeFace);
        assertThat(gm, didNotReceiveMessageContaining("Invalid"));
    }

    @Test
    void testInvalidFace() throws SQLException {
        long oldFace = 112358;
        faceSetter.setFaceFor(creature, oldFace);
        Properties properties = new Properties();
        properties.setProperty("face", "abc");
        properties.setProperty("confirm", "true");
        new CreatureCustomiserQuestion(gm, creature, faceSetter, modelSetter, modelOptions).answer(properties);

        assertEquals(oldFace, (long)faceSetter.getFaceFor(creature));
        assertNull(factory.getCommunicator(gm).sendCustomizeFace);
        assertThat(gm, receivedMessageContaining("Invalid"));
    }

    @Test
    void testAsksForFaceIfModelSetHuman() throws SQLException {
        String oldModel = "old.model";
        modelSetter.setModelFor(creature, oldModel);
        assert faceSetter.getFaceFor(creature) == null;
        Properties properties = new Properties();
        properties.setProperty("model", "human");
        properties.setProperty("confirm", "true");
        new CreatureCustomiserQuestion(gm, creature, faceSetter, modelSetter, modelOptions).answer(properties);

        assertEquals(HUMAN_MODEL_NAME, modelSetter.getModelFor(creature));
        assertNotNull(factory.getCommunicator(gm).sendCustomizeFace);
    }

    @Test
    void testModelSetTrader() throws SQLException {
        String oldModel = "old.model";
        modelSetter.setModelFor(creature, oldModel);
        Properties properties = new Properties();
        properties.setProperty("model", "trader");
        properties.setProperty("custom_model", "blah");
        properties.setProperty("confirm", "true");
        new CreatureCustomiserQuestion(gm, creature, faceSetter, modelSetter, modelOptions).answer(properties);

        assertEquals(TRADER_MODEL_NAME, modelSetter.getModelFor(creature));
        assertThat(gm, receivedMessageContaining(MODEL_CHANGE_SUCCESS));
        assertThat(gm, didNotReceiveMessageContaining(MODEL_CHANGE_FAILURE));
    }

    @Test
    void testModelSetHuman() throws SQLException {
        String oldModel = "old.model";
        modelSetter.setModelFor(creature, oldModel);
        Properties properties = new Properties();
        properties.setProperty("model", "human");
        properties.setProperty("custom_model", "blah");
        properties.setProperty("confirm", "true");
        new CreatureCustomiserQuestion(gm, creature, faceSetter, modelSetter, modelOptions).answer(properties);

        assertEquals(HUMAN_MODEL_NAME, modelSetter.getModelFor(creature));
        assertThat(gm, receivedMessageContaining(MODEL_CHANGE_SUCCESS));
        assertThat(gm, didNotReceiveMessageContaining(MODEL_CHANGE_FAILURE));
    }

    @Test
    void testModelSetCustom() throws SQLException {
        String oldModel = "old.model";
        String customModel = "custom.model";
        modelSetter.setModelFor(creature, oldModel);
        Properties properties = new Properties();
        properties.setProperty("model", "custom");
        properties.setProperty("custom_model", customModel);
        properties.setProperty("confirm", "true");
        new CreatureCustomiserQuestion(gm, creature, faceSetter, modelSetter, modelOptions).answer(properties);

        assertEquals(customModel, modelSetter.getModelFor(creature));
        assertThat(gm, receivedMessageContaining(MODEL_CHANGE_SUCCESS));
        assertThat(gm, didNotReceiveMessageContaining(MODEL_CHANGE_FAILURE));
    }
}
