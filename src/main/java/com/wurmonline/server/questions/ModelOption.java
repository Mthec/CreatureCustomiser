package com.wurmonline.server.questions;

import com.wurmonline.shared.util.StringUtilities;

public enum ModelOption {
    DEFAULT, TRADER, HUMAN, CUSTOM;

    public final String id;
    public final String label;

    ModelOption() {
        id = this.name().toLowerCase();
        label = StringUtilities.raiseFirstLetter(id);
    }
}
