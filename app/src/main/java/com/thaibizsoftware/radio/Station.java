package com.thaibizsoftware.radio;

public class Station {
    private String name;
    private String freq;
    private String url;
    private String type; // mp3, aac, hls
    private String logo;

    public Station(String name, String freq, String url, String type, String logo) {
        this.name = name;
        this.freq = freq;
        this.url = url;
        this.type = type;
        this.logo = logo;
    }

    public String getName() { return name; }
    public String getFreq() { return freq; }
    public String getUrl() { return url; }
    public String getType() { return type; }
    public String getLogoUrl() {
        return "https://static.mytuner.mobi/media/tvos_radios/" + logo;
    }
}
