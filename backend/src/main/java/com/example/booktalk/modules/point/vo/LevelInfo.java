package com.example.booktalk.modules.point.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LevelInfo {

    private int level;
    private String levelName;
    private int minPoints;
    private Integer nextLevelPoints;

    public static final List<LevelInfo> TIERS = List.of(
            new LevelInfo(1, "初入书斋", 0, 100),
            new LevelInfo(2, "涉猎群书", 100, 300),
            new LevelInfo(3, "书海泛舟", 300, 700),
            new LevelInfo(4, "博闻强识", 700, 1500),
            new LevelInfo(5, "藏书大家", 1500, 3000),
            new LevelInfo(6, "一代宗师", 3000, null)
    );

    public static LevelInfo fromPoints(Integer points) {
        int p = points == null ? 0 : Math.max(0, points);
        LevelInfo matched = TIERS.get(0);
        for (LevelInfo tier : TIERS) {
            if (p >= tier.minPoints) {
                matched = tier;
            }
        }
        return new LevelInfo(matched.level, matched.levelName, matched.minPoints, matched.nextLevelPoints);
    }
}
