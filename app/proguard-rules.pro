# Keep enum names used for SharedPreferences persistence
-keepclassmembers enum app.bordas.core.Side {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keepclassmembers enum app.bordas.core.Gesture {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keepclassmembers enum app.bordas.core.ActionType {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keepclassmembers enum app.bordas.core.IntentLaunchMode {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
