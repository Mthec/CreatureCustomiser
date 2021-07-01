package com.wurmonline.server.questions;

import com.wurmonline.server.creatures.Creature;
import mod.wurmunlimited.bml.BML;
import mod.wurmunlimited.npcs.FaceSetter;
import org.jetbrains.annotations.Nullable;

import java.util.Properties;
import java.util.Random;
import java.util.logging.Logger;

public class FaceSetterQuestionPart extends AbstractCreatureCustomiserQuestionPart {
    static class FaceResponse {

        public final long face;
        public final boolean wasRandom;
        public final boolean wasError;
        private FaceResponse(long face, boolean wasRandom, boolean wasError) {
            this.face = face;
            this.wasRandom = wasRandom;
            this.wasError = wasError;
        }

    }

    private final Creature creature;
    private static final Logger logger = Logger.getLogger(FaceSetterQuestionPart.class.getName());
    private static final Random r = new Random();
    private static final int faceMaxChars = Long.toString(Long.MAX_VALUE).length();
    private final String face;

    public FaceSetterQuestionPart(FaceSetter faceSetter, @Nullable Creature creature) {
        this.creature = creature;
        String modelName;
        if (creature == null) {
            face = "";
        } else {
            Long maybeFace = faceSetter.getFaceFor(creature);
            if (maybeFace != null) {
                face = Long.toString(maybeFace);
            } else {
                face = "";
            }
        }
    }

    public BML addQuestion(BML bml) {
        return bml
               .harray(b -> b.label("Face:").entry("face", face, faceMaxChars))
               .text("Leave blank to create a face on the next screen, or paste a face code here.  Only applies if model is 'Human'.").italic()
               .newLine();
    }

    public FaceResponse getFace(Properties answers) {
        String faceString = getStringOrDefault(answers, "face", "");
        long face;
        boolean faceWasRandom = true;
        boolean wasError = false;
        if (faceString.isEmpty()) {
            face = getNewFace();
        } else {
            try {
                face = Long.parseLong(faceString);
                faceWasRandom = false;
            } catch (NumberFormatException e) {
                wasError = true;
                face = getNewFace();
            }
        }

        return new FaceResponse(face, faceWasRandom, wasError);
    }

    private long getNewFace() {
        if (creature != null) {
            return creature.getWurmId();
        }

        return r.nextLong();
    }
}
