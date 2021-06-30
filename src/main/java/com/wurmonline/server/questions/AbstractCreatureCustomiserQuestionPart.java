package com.wurmonline.server.questions;

import java.util.Properties;

public abstract class AbstractCreatureCustomiserQuestionPart {
    protected String getStringOrDefault(Properties answers, String id, String _default) {
        String f = answers.getProperty(id);
        if (f != null) {
            return f;
        }
        return _default;
    }
}
