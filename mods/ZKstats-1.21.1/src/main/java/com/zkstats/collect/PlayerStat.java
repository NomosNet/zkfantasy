package com.zkstats.collect;

import java.util.UUID;

public record PlayerStat(UUID uuid, long playTimeTicks, long playerKills, long deaths, long mobKills) {
}
