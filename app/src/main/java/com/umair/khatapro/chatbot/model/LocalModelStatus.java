package com.umair.khatapro.chatbot.model;

public class LocalModelStatus {
    public boolean modelFilePresent;
    public String modelFileName = "";
    public String modelFilePath = "";
    public long modelSizeBytes = 0L;
    public boolean runtimeLibraryPresent;
    public boolean modelLoaded;
    public boolean deterministicOnly;
    public long totalRamMb;
    public long availableRamMb;
    public boolean isLowRamDevice;
    public String activeEngineName = "Deterministic Ledger + Local TF-IDF";
    public String statusSummary = "";
}
