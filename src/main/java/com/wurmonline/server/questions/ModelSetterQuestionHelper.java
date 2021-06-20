package com.wurmonline.server.questions;

import com.wurmonline.server.creatures.Creature;
import mod.wurmunlimited.bml.BML;
import mod.wurmunlimited.npcs.ModelSetter;
import org.jetbrains.annotations.Nullable;

import java.util.Properties;
import java.util.logging.Logger;

import static mod.wurmunlimited.npcs.ModelSetter.HUMAN_MODEL_NAME;

public class ModelSetterQuestionHelper extends AbstractCreatureCustomiserQuestionHelper {
    enum ModelOption {
        DEFAULT, HUMAN, CUSTOM
    }

    private static final Logger logger = Logger.getLogger(ModelSetterQuestionHelper.class.getName());
    private final ModelOption modelOption;
    private final String customModel;
    private final String defaultLabel;

    public ModelSetterQuestionHelper(ModelSetter modelSetter, @Nullable Creature creature, String defaultLabel) {
        this.defaultLabel = defaultLabel;
        String modelName;
        if (creature == null) {
            modelName = "";
        } else {
            modelName = modelSetter.getModelFor(creature);
            if (modelName.equals(creature.getTemplate().getModelName())) {
                modelName = "";
            }
        }

        if (modelName.isEmpty()) {
            this.modelOption = ModelOption.DEFAULT;
            this.customModel = "";
        } else {
            if (modelName.equals("model.creature.humanoid.human.player")) {
                this.modelOption = ModelOption.HUMAN;
                this.customModel = "";
            } else {
                this.modelOption = ModelOption.CUSTOM;
                this.customModel = modelName;
            }
        }
    }

    public BML addQuestion(BML bml) {
        return bml.text("Which model should this character use?")
                  .text("Select 'Human' for customisable face and clothing.")
                  .text("Select 'Custom' and provide a model below to use any model.")
                  .harray(b -> b.label("Model: ")
                                .radio("model", "default", defaultLabel, modelOption == ModelOption.DEFAULT)
                                .radio("model", "human", "Human", modelOption == ModelOption.HUMAN)
                                .radio("model", "custom", "Custom", modelOption == ModelOption.CUSTOM))
                  .entry("custom_model", customModel, 50)
                  .newLine();
    }

    public String getModelName(Properties answers, String _default) {
        String model = getStringOrDefault(answers, "model", "default");
        String modelName;
        if (model.equals("human")) {
            modelName = HUMAN_MODEL_NAME;
        } else if (model.equals("custom")) {
            modelName = getStringOrDefault(answers, "custom_model", _default);
        } else {
            modelName = _default;
        }

        return modelName;
    }
}
