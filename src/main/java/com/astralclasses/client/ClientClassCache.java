package com.astralclasses.client;

import com.astralclasses.data.PlayerClassData;

public class ClientClassCache {
    private static PlayerClassData cachedData = new PlayerClassData();

    public static PlayerClassData get() {
        return cachedData;
    }

    public static void set(PlayerClassData data) {
        cachedData = data == null ? new PlayerClassData() : data;
    }
}
