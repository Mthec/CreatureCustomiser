package com.wurmonline.server.questions;

import com.wurmonline.server.creatures.Creature;
import com.wurmonline.server.players.Player;
import mod.wurmunlimited.bml.BMLBuilder;
import mod.wurmunlimited.npcs.FaceSetter;
import mod.wurmunlimited.npcs.FaceSetters;
import mod.wurmunlimited.npcs.ModelSetter;
import mod.wurmunlimited.npcs.db.FaceSetterDatabase;

import java.sql.SQLException;
import java.util.Properties;

import static mod.wurmunlimited.npcs.FaceSetter.FACE_CHANGE_FAILURE;
import static mod.wurmunlimited.npcs.FaceSetter.FACE_CHANGE_SUCCESS;
import static mod.wurmunlimited.npcs.ModelSetter.*;

public class CreatureCustomiserQuestion extends Question {
    private final Creature creature;
    private final FaceSetter faceSetter;
    private final FaceSetterQuestionPart face;
    private final ModelSetter modelSetter;
    private final ModelSetterQuestionPart model;    
    
    public CreatureCustomiserQuestion(Creature responder, Creature creature, FaceSetter faceSetter, ModelSetter modelSetter, ModelOption... options) {
        super(responder, "Customise " + creature.getName() + "'s Appearance", "", MANAGETRADER, creature.getWurmId());
        this.creature = creature;
        this.faceSetter = faceSetter;
        face = new FaceSetterQuestionPart(faceSetter, creature);
        this.modelSetter = modelSetter;
        ModelSetterQuestionPart model = null;
        try {
            model = new ModelSetterQuestionPart(modelSetter, creature, options);
        } catch (ModelSetterQuestionPart.NoValidModelException e) {
            logger.warning("No valid model found, this should never happen.");
            e.printStackTrace();
        }
        this.model = model;
    }

    protected boolean wasConfirmed() {
        String val = getAnswer().getProperty("confirm");
        return val != null && val.equals("true");
    }

    protected Creature withTempFace(FaceSetterDatabase.WithTempFace withTempFace, long tempFace) throws Exception {
        return faceSetter.withTempFace(withTempFace, tempFace);
    }

    private void checkSaveFace(Creature creature, boolean isHuman) {
        FaceSetterQuestionPart.FaceResponse response = face.getFace(getAnswer());
        if (response.wasError) {
            getResponder().getCommunicator().sendAlertServerMessage("Invalid face value, ignoring.");
        } else if (response.wasRandom) {
            if (isHuman) {
                try {
                    getResponder().getCommunicator().sendCustomizeFace(response.face, faceSetter.createIdFor(creature, (Player)getResponder()));
                } catch (FaceSetters.TooManyTransactionsException e) {
                    logger.warning(e.getMessage());
                    getResponder().getCommunicator().sendAlertServerMessage(e.getMessage());
                }
            } else {
                faceSetter.deleteFaceFor(creature);
            }
        } else {
            try {
                if (faceSetter.setFaceFor(creature, response.face)) {
                    getResponder().getCommunicator().sendNormalServerMessage(creature.getName() + FACE_CHANGE_SUCCESS);
                }
            } catch (SQLException e) {
                getResponder().getCommunicator().sendNormalServerMessage(creature.getName() + FACE_CHANGE_FAILURE);
                logger.warning("Failed to set face (" + response.face + ") for (" + creature.getWurmId() + ").");
                e.printStackTrace();
            }
        }
    }

    protected void checkSaveModel(Creature creature) {
        String currentModel = modelSetter.getModelFor(creature);
        String modelName = model.getModelName(getAnswer(), HUMAN_MODEL_NAME);
        if (!modelName.equals(currentModel)) {
            try {
                modelSetter.setModelFor(creature, modelName);
                getResponder().getCommunicator().sendNormalServerMessage(creature.getName() + MODEL_CHANGE_SUCCESS);
            } catch (SQLException e) {
                getResponder().getCommunicator().sendNormalServerMessage(creature.getName() + MODEL_CHANGE_FAILURE);
                logger.warning("Failed to set model (" + modelName + ") for (" + creature.getWurmId() + ").");
                e.printStackTrace();
            }
        }

        checkSaveFace(creature, modelName.equals(HUMAN_MODEL_NAME));
    }

    @Override
    public void answer(Properties answers) {
        setAnswer(answers);

        if (wasConfirmed()) {
            checkSaveModel(creature);
        }
    }
    
    @Override
    public void sendQuestion() {
        String bml = model.addQuestion(
                face.addQuestion(new BMLBuilder(id)
                .text("Customise " + creature.getName() + "'s face (if human), and model.")
                .newLine()))
                .harray(b -> b.button("confirm", "Confirm").spacer().button("cancel", "Cancel"))
                .build();

        getResponder().getCommunicator().sendBml(400, 350, true, true, bml, 200, 200, 200, title);
    }
}
