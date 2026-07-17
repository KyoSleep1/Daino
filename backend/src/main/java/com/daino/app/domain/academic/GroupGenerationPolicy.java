package com.daino.app.domain.academic;

import java.util.ArrayList;
import java.util.List;

public class GroupGenerationPolicy {
    public List<GroupCoordinates> initialGroups() {
        List<GroupCoordinates> groups = new ArrayList<>(45);
        for (int term = 1; term <= 9; term++) {
            for (int section = 1; section <= 5; section++) {
                groups.add(new GroupCoordinates(section, term, term + "-" + section));
            }
        }
        return List.copyOf(groups);
    }

    public record GroupCoordinates(int section, int term, String label) {
    }
}
