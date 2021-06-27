package com.wurmonline.server.questions;

import com.wurmonline.server.creatures.Creature;
import com.wurmonline.shared.util.StringUtilities;
import mod.wurmunlimited.bml.BML;
import mod.wurmunlimited.npcs.ModelSetter;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;
import java.util.Properties;
import java.util.logging.Logger;

import static mod.wurmunlimited.npcs.ModelSetter.HUMAN_MODEL_NAME;
import static mod.wurmunlimited.npcs.ModelSetter.TRADER_MODEL_NAME;

public class ModelSetterQuestionHelper extends AbstractCreatureCustomiserQuestionHelper {
    public static class NoValidModelException extends Exception {
        public final String modelName;
        public final ModelOption[] options;

        public NoValidModelException(String modelName, ModelOption[] options) {
            super("No valid model found in provided options.");
            this.modelName = modelName;
            this.options = options;
        }
    }

    public enum ModelOption {
        DEFAULT, TRADER, HUMAN, CUSTOM;

        private final String id;
        private final String label;

        ModelOption() {
            id = this.name().toLowerCase();
            label = StringUtilities.raiseFirstLetter(id);
        }
    }

    private static final Logger logger = Logger.getLogger(ModelSetterQuestionHelper.class.getName());
    private final ModelOption modelOption;
    private final String customModel;
    private final List<ModelOption> options;

    public ModelSetterQuestionHelper(ModelOption... options) {
        this.modelOption = options[0];
        this.customModel = "";
        this.options = Arrays.asList(options);
    }

    public ModelSetterQuestionHelper(ModelSetter modelSetter, @Nullable Creature creature, ModelOption... options) throws NoValidModelException {
        this.options = Arrays.asList(options);
        if (creature == null) {
            this.modelOption = options[0];
            this.customModel = "";
        } else {
            String modelName = modelSetter.getModelFor(creature);
            ModelOption current = null;
            for (ModelOption option : options) {
                if (current != null) {
                    break;
                }
                switch (option) {
                    case DEFAULT:
                        if (modelName.equals(creature.getTemplate().getModelName())) {
                            current = ModelOption.DEFAULT;
                        }
                        break;
                    case TRADER:
                        if (modelName.equals(TRADER_MODEL_NAME)) {
                            current = ModelOption.TRADER;
                        }
                        break;
                    case HUMAN:
                        if (modelName.equals(HUMAN_MODEL_NAME)) {
                            current = ModelOption.HUMAN;
                        }
                        break;
                    case CUSTOM:
                        current = ModelOption.CUSTOM;
                        break;
                }
            }

            if (current == null) {
                throw new NoValidModelException(modelName, options);
            }

            modelOption = current;
            if (modelOption == ModelOption.CUSTOM) {
                customModel = modelName;
            } else {
                customModel = "";
            }
        }
    }

    public BML addQuestion(BML bml) {
        return bml.text("Which model should this character use?")
                  .text("Select 'Human' for customisable face and clothing.")
                  .text("Select 'Custom' and provide a model below to use any model.")
                  .harray(b -> b.label("Model: ").forEach(options, (option, b2) -> b2
                                .radio("model", option.id, option.label, modelOption == option)))
                  .If(options.contains(ModelOption.CUSTOM), b -> b.entry("custom_model", customModel, 50))
                  .newLine();
    }

    public String getModelName(Properties answers, String _default) {
        String model = getStringOrDefault(answers, "model", options.get(0).id);
        String modelName;

        for (ModelOption option : options) {
            if (model.equals(option.id)) {
                switch (option) {
                    case DEFAULT:
                        return _default;
                    case TRADER:
                        return TRADER_MODEL_NAME;
                    case HUMAN:
                        return HUMAN_MODEL_NAME;
                    case CUSTOM:
                        return getStringOrDefault(answers, "custom_model", _default);
                }
            }
        }

        return _default;
    }
}
