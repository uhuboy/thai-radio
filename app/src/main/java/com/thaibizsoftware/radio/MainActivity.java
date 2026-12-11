package com.thaibizsoftware.radio;

import android.content.ComponentName;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.media3.common.MediaItem;
import androidx.media3.common.MediaMetadata;
import androidx.media3.common.PlaybackException;
import androidx.media3.common.Player;
import androidx.media3.session.MediaController;
import androidx.media3.session.SessionToken;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.common.util.concurrent.MoreExecutors;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;

public class MainActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private StationAdapter adapter;
    private List<Station> stationList = new ArrayList<>();

    // เปลี่ยนจาก ExoPlayer มาเป็น MediaController เพื่อสั่งงาน RadioService
    private ListenableFuture<MediaController> controllerFuture;
    private MediaController mediaController;

    private TextView textNowPlaying, textStatus;
    private Button btnStop;
    private EditText searchEditText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        recyclerView = findViewById(R.id.recyclerView);
        textNowPlaying = findViewById(R.id.textNowPlaying);
        textStatus = findViewById(R.id.textStatus);
        btnStop = findViewById(R.id.btnStop);
        searchEditText = findViewById(R.id.searchEditText);

        initStations();

        recyclerView.setLayoutManager(new GridLayoutManager(this, 2));
        adapter = new StationAdapter(stationList, (station, position) -> playStation(station));
        recyclerView.setAdapter(adapter);

        searchEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.filter(s.toString());
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        btnStop.setOnClickListener(v -> {
            if (mediaController != null) {
                mediaController.stop();
                textNowPlaying.setText("หยุดการเล่นแล้ว");
                textStatus.setText("เลือกสถานีเพื่อเริ่มฟัง");
            }
        });
    }

    @Override
    protected void onStart() {
        super.onStart();
        // เชื่อมต่อกับ RadioService เมื่อเปิดหน้าแอปขึ้นมา
        SessionToken sessionToken = new SessionToken(this, new ComponentName(this, RadioService.class));
        controllerFuture = new MediaController.Builder(this, sessionToken).buildAsync();
        controllerFuture.addListener(() -> {
            try {
                mediaController = controllerFuture.get();
                setupPlayerListener();
                updateUIWithCurrentPlayback();
            } catch (ExecutionException | InterruptedException e) {
                e.printStackTrace();
            }
        }, MoreExecutors.directExecutor());
    }

    @Override
    protected void onStop() {
        super.onStop();
        // ตัดการเชื่อมต่อรีโมทหน้าจอเมื่อพับแอป (แต่ตัว RadioService จะยังคงเล่นเสียงต่อไปเบื้องหลัง!)
        MediaController.releaseFuture(controllerFuture);
        mediaController = null;
    }

    private void setupPlayerListener() {
        if (mediaController == null) return;
        mediaController.addListener(new Player.Listener() {
            @Override
            public void onPlaybackStateChanged(int state) {
                switch (state) {
                    case Player.STATE_BUFFERING:
                        textStatus.setText("กำลังเชื่อมต่อและรอสัญญาณเสียง...");
                        break;
                    case Player.STATE_READY:
                        if (mediaController.isPlaying()) {
                            textStatus.setText("กำลังเล่นวิทยุออนไลน์");
                        }
                        break;
                    case Player.STATE_ENDED:
                        textStatus.setText("สิ้นสุดการสตรีมเสียง");
                        break;
                    case Player.STATE_IDLE:
                        textStatus.setText("ยังไม่ได้เล่น");
                        break;
                }
            }

            @Override
            public void onPlayerError(PlaybackException error) {
                textStatus.setText("ไม่สามารถเล่นได้: ลิงก์เสียหรือขาดการติดต่ออินเทอร์เน็ต");
            }
        });
    }

    private void updateUIWithCurrentPlayback() {
        // กรณีผู้ใช้พับแอปไปนานๆ แล้วกดกลับเข้ามาใหม่ ให้อัปเดตชื่อคลื่นที่กำลังเล่นค้างไว้ให้ตรงกัน
        if (mediaController != null && mediaController.getCurrentMediaItem() != null) {
            MediaMetadata metadata = mediaController.getMediaMetadata();
            if (metadata.title != null) {
                textNowPlaying.setText(metadata.title);
            }
            if (mediaController.isPlaying()) {
                textStatus.setText("กำลังเล่นวิทยุออนไลน์");
            }
        }
    }

    private void playStation(Station station) {
        if (mediaController == null) return;

        textNowPlaying.setText(station.getName() + " (" + station.getFreq() + ")");
        textStatus.setText("กำลังเชื่อมต่อ...");

        // แนบ Metadata (ชื่อสถานี, ความถี่, รูปโลโก้) เพื่อให้ไปแสดงบน Notification Bar และหน้าจอล็อกสกรีน
        MediaMetadata metadata = new MediaMetadata.Builder()
                .setTitle(station.getName())
                .setArtist(station.getFreq())
                .setArtworkUri(Uri.parse(station.getLogoUrl()))
                .build();

        MediaItem mediaItem = new MediaItem.Builder()
                .setUri(station.getUrl())
                .setMediaMetadata(metadata)
                .build();

        mediaController.setMediaItem(mediaItem);
        mediaController.prepare();
        mediaController.play();
    }

    private void initStations() {
        stationList.clear();
        stationList.add(new Station("COOL Fahrenheit", "93.0 FM", "https://coolism-web.cdn.byteark.com/;stream/1", "mp3", "327/cool-fahrenheit-93-fm.2ff81618.jpg"));
        stationList.add(new Station("Green Wave 106.5 FM", "106.5 FM", "https://atimeonline3.smartclick.co.th/green", "aac", "815/green-wave-1065-fm.72ebc608.jpg"));
        stationList.add(new Station("FLEX 104.5 FM", "104.5 FM", "https://streaming.flexconnect.net/voiceflex/voiceflex/playlist.m3u8", "hls", "198/flex-1045-fm.aede0a20.jpg"));
        stationList.add(new Station("EFM 94.0", "94.0 FM", "https://atimeonline3.smartclick.co.th/efm", "aac", "814/efm-1045.917de03a.jpg"));
        stationList.add(new Station("GREAT 93 · ONLINE", "ออนไลน์", "https://radio.vpsthai.net/proxy/qndrbfic/stream", "aac", "662/great-93.ba949606.png"));
        stationList.add(new Station("90 ลูกทุ่ง รักไทย", "90.0 FM", "https://radio11.plathong.net/8896/;stream.mp3", "mp3", "172/90-luukthung-rakaithy.db0b0052.jpg"));
        stationList.add(new Station("FM 95 ลูกทุ่งมหานคร อสมท", "95.0 FM", "https://play-fm95.mcot.net/fm95/fm95.m3u8", "hls", "379/fm-95-luukthungmhaankhr-smth.fce400b5.png"));
        stationList.add(new Station("FM 96.5 คลื่นความคิด Thinking Radio", "96.5 FM", "https://play-fm965.mcot.net/fm965/fm965.m3u8", "hls", "367/fm-965-khluuenkhwaamkhid-thinking-radio.c01e225c.png"));
        stationList.add(new Station("ลูกทุ่งเน็ตเวิร์ก (Looktung Network)", "98.5 FM", "https://cdn-th2.livestreaming.in.th/shoutcast/8200", "mp3", "796/luukthungentewir-looktung-network.c0cfedaf.png"));
        stationList.add(new Station("เพลงสตริงเก่า Eingdoi Radio", "ออนไลน์", "https://radio1.ohmi-design.com/8170/;", "mp3", "446/ephlngstringekaa-eingdoi-radio.81a3b94a.png"));
        stationList.add(new Station("FM 100.5 News", "100.5 FM", "https://play-fm1005.mcot.net/fm1005/fm1005.m3u8", "hls", "381/fm-1005-news.6efa9833.png"));
        stationList.add(new Station("Smooth FM 105.5", "105.5 FM", "https://play-fm1055.mcot.net/fm1055/fm1055.m3u8", "hls", "345/smooth-fm-1055.3931f0a7.png"));
        stationList.add(new Station("90.5 Smart News มิติข่าว", "90.5 FM", "https://live1.smartbomb.co.th/live", "mp3", "328/905-smart-news-mitikhaaw.b742cb9c.jpg"));
        stationList.add(new Station("บุญมา พันดวง (Boonma FM)", "ลำปาง", "https://radio9.plathong.net/7214/;stream.mp3?_t=1790241735169", "mp3", "178/buymaa-phandwng.f0bc4fa2.png"));
        stationList.add(new Station("Hotwave Online", "ออนไลน์", "https://atimeonline3.smartclick.co.th/hotwave", "aac", "179/hotwave-online.1fdd400e.jpg"));
        stationList.add(new Station("เพลงลูกทุ่งหมอลำ กันตรึม ไทยลานนาเรดิโอ", "ออนไลน์", "https://inter.lannaradio.com/radio/8040/radio.mp3", "mp3", "894/ephlngluukthunghmlam-kantruem-aithylaannaaerdio.123895e8.png"));
        stationList.add(new Station("เดอะช็อค The Shock 101", "101.0 FM", "https://streaming.flexconnect.net/voiceflex/voiceflex/playlist.m3u8", "hls", "169/the-shock-fm101.d8f9571b.png"));
        stationList.add(new Station("Thai Music", "ออนไลน์", "https://listen.thai-radio.net/trlq", "mp3", "637/thai-music.7b855e88.png"));
        stationList.add(new Station("Surf Radio", "102.5 FM", "https://stream.surf.radio/surf1025", "aac", "452/surf-1025-fm.f2a7db1b.png"));
        stationList.add(new Station("MUNforward", "93.0 FM", "https://cdn-th2.livestreaming.in.th/shoutcast/8730", "mp3", "370/munfoward.4cdee177.png"));
        stationList.add(new Station("Huahin Radio Thailand เพลงลูกทุ่ง", "ออนไลน์", "https://radio10.plathong.net/7008/;stream.mp3", "mp3", "043/ephlngluukthung-huahin-radio.c6db6f26.png"));
        stationList.add(new Station("MUNforward Xtra", "102.5 FM", "https://cdn-th2.livestreaming.in.th/shoutcast/8795", "mp3", "870/munforward-xtra.e50bd44b.png"));
        stationList.add(new Station("เพลงลูกทุ่ง จั๊กกะจี่เรดิโอ", "ออนไลน์", "https://radio10.plathong.net/7100/;stream.mp3", "mp3", "519/ephlngluukthung-cchakkacchiierdio.eb567791.jpg"));
        stationList.add(new Station("รักษ์ปักษ์ใต้เรดิโอ", "สุราษฎร์ธานี", "https://radio10.plathong.net/7100/;stream.mp3", "mp3", "406/rakspaksait-erdio.a2e89035.png"));
        stationList.add(new Station("GREAT 93 · ONAIR", "ออนไลน์", "https://radio.vpsthai.net/proxy/fbpiaobw/stream", "aac", "682/great-online-thailand.5a600f1b.png"));
        stationList.add(new Station("เพลงสตริง สบายดี เรดิโอ Thailand", "แพร่", "https://radio9.plathong.net/7264/;stream.mp3", "mp3", "781/sabai-sabai-radio.8acc6d30.png"));
        stationList.add(new Station("เพลงลูกทุ่ง Looktung Eingdoi Station", "ออนไลน์", "https://inter.lannaradio.com/radio/8000/radio.mp3", "mp3", "816/ephlngluukthung-looktung-eingdoi-station.28ce6084.jpg"));
        stationList.add(new Station("สวท.สงขลา FM 90.5 MHz RadioThailand", "90.5 FM", "https://radio-org-01-ott.prd.go.th/ska_fm90_5", "mp3", "580/swthsngkhlaa-fm-905-mhz-radiothailand.95aec903.jpg"));
        stationList.add(new Station("Good. 95.5 Hatyai", "95.5 FM", "https://a.hostpleng.cloud/9114/live", "mp3", "784/good-955-hatyai.b9f2096f.jpg"));
        stationList.add(new Station("104 GREEN FM", "104.0 FM", "https://radio14.plathong.net/7072/;stream.mp3", "mp3", "342/104-green-fm.d3d8dfee.jpg"));
        stationList.add(new Station("XFM 91.0", "91.0 FM", "https://radio12.plathong.net/7360/;stream.mp3", "mp3", "956/xfm-945.fd646c2e.jpg"));
        stationList.add(new Station("Beats FM", "101.25 FM", "https://radio14.plathong.net/7208/;stream.mp3", "aac", "791/beats-fm2.e9b3865d.jpg"));
        stationList.add(new Station("สวท.สงขลา FM 89.5 MHz RadioThailand", "89.5 FM", "https://radio-org-01-ott.prd.go.th/ska_fm89_50", "mp3", "579/swthsngkhlaa-fm-895-mhz-radiothailand.97fe3c94.jpg"));
        stationList.add(new Station("onairPLUS · PassionFM Hatyai Songkhla", "ออนไลน์", "https://media.onair.one/8170/my/;", "aac", "499/onair-plus-hatyai-songkhla.59dffa1b.jpg"));
        stationList.add(new Station("CityLife Radio Si Racha", "ออนไลน์", "https://radio14.plathong.net/8076/;stream.mp3", "mp3", "205/citylife-fm.19a6baf5.jpg"));
        stationList.add(new Station("94FMCLUB HATYAI", "94.0 FM", "https://media.onair.one/8130/94fmclub", "aac", "718/94fmclub-hatyai.bc4ac534.jpg"));
        stationList.add(new Station("วัดป่าไทรงาม (Wat Sai Ngam)", "ออนไลน์", "https://radio10.plathong.net/7110/;", "mp3", "917/wadpaaaithrngaam-wat-sai-ngam.b10b28c6.jpg"));
        stationList.add(new Station("buengkanradio", "บึงกาฬ", "https://c16.radioboss.fm/stream/332", "mp3", "287/thai-democracy.4162a034.jpg"));
        stationList.add(new Station("Khonrrakradio", "ปราจีนบุรี", "https://radio14.plathong.net/7338", "mp3", "782/khonrrakradio.313f35a4.png"));
        stationList.add(new Station("GoodFM Thailand", "ออนไลน์", "https://a.hostpleng.cloud/8062/live", "mp3", "372/good-fm-thailand.9efd9574.jpg"));
        stationList.add(new Station("FM88 Nongkhai Radio", "88.0 FM", "https://radio14.plathong.net/7114/;stream.mp3?_t=1790845130469", "mp3", "403/fm88-nongkhai-radio.3c1396af.jpg"));
        stationList.add(new Station("Sunshine Radio Pattaya", "107.7 FM", "https://cdn-th2.livestreaming.in.th/shoutcast/8030", "mp3", "824/sunshine-radio.260fbd0e.jpg"));
        stationList.add(new Station("8090 Music", "ออนไลน์", "https://8090music.duckdns.org/listen/8090_music/radio.mp3", "mp3", "504/8090-radio.6feb889d.png"));
        stationList.add(new Station("สวท นครราชสีมา", "105.2 FM", "https://radio-org-01-ott.prd.go.th/nma_fm105_25", "mp3", "407/swth-nkhrraachsiimaa.8aea399d.jpg"));
        stationList.add(new Station("Xansiam", "ออนไลน์", "https://radio12.plathong.net/8480/live", "mp3", "591/xansiam.74ab5b09.jpg"));
        stationList.add(new Station("97 Tourist Station", "97.0 FM", "https://a.hostpleng.cloud/8062/live.mp3", "mp3", "593/97-tourist-station.17525e9a.jpg"));
        stationList.add(new Station("Phuket LIVE 89.5 FM", "89.5 FM", "https://radio9.plathong.net/8020/;stream.mp3", "mp3", "389/phuket-live-895-fm.632316dc.png"));
        stationList.add(new Station("Keangun Radio เขียนกันเรดิโอ", "ออนไลน์", "https://radio9.plathong.net/7054/;stream.mp3", "mp3", "578/keangun-radio-ekhiiynkanerdio.44dfe7da.png"));
        stationList.add(new Station("สถานีวิทยุส่วนภูมิภาค MCOT Radio นครศรีธรรมราช", "104.5 FM", "https://lb-media.mcot.net/RegionRadio/Chanthaburi.stream_aac/playlist.m3u8", "hls", "vm4z3fhmyesb.png"));
        stationList.add(new Station("สวท.เชียงราย 95.75 MHz Chiangrai", "95.75 MHz", "https://radio-org-01-ott.prd.go.th/cri_fm95_75", "mp3", "341/swthechiiyngraay-9575-mhz-chiangrai.5080b197.png"));
        stationList.add(new Station("Farclubradio", "ออนไลน์", "https://radio14.plathong.net/7030/stream", "mp3", "361/farclubradio.4cd1c240.jpg"));
        stationList.add(new Station("James Radio", "90.9 FM", "https://radio14.plathong.net/7120/;stream.mp3", "mp3", "309/james-radio.a3dc4a1f.jpg"));
        stationList.add(new Station("โสรยามิวสิค", "ออนไลน์", "https://radio9.plathong.net/7264/;stream.mp3", "mp3", "cwkbwqxz6epw.png"));
        stationList.add(new Station("NR Sports Radio", "ออนไลน์", "https://radio9.plathong.net/7146/;stream.mp3", "mp3", "303/nr-sports-radio.888dabbf.png"));
        stationList.add(new Station("Topviewpoint Radio 93.75 แพร่", "93.75 FM", "https://radio9.plathong.net/7146/;stream.mp3", "mp3", "168/top-view-point-radio.7c74e932.png"));
        stationList.add(new Station("สวท.ภูเก็ต Thailand Radio Station Phuket", "96.7 FM", "https://radio-org-01-ott.prd.go.th/pkt_fm96_75", "mp3", "666/swthphuuekt-thailand-radio-station-phuket.7d7b067a.jpg"));
        stationList.add(new Station("กองทัพไทย กทม. FM 101.0 MHz", "101.0 FM", "https://radio14.plathong.net/7086/;", "mp3", "665/kngthaphaithy-kthm-fm-10100-mhz-royal-thai-armed-forces-bangkok.2a2e982a.png"));
        stationList.add(new Station("Northeastenjoymusic", "ออนไลน์", "https://radio10.plathong.net/7084/;stream.mp3", "mp3", "310/northeastenjoymusic.1fcc39b3.png"));
        stationList.add(new Station("95.5 Mhz สวท.สุราษฎร์ธานี Surat Thani", "95.5 FM", "https://radio-org-01-ott.prd.go.th/sni_fm95_50", "mp3", "326/955-mhz-swthsuraasdrthaanii-surat-thani.2cb59bfa.png"));
        stationList.add(new Station("Sweet Wave Radio FM 89.75", "89.75 FM", "https://hp2.hostpleng.cloud/8136/stream", "mp3", "772/sweet-wave-radio-fm-8975.8e7e4d2a.png"));
        stationList.add(new Station("iBestradio", "หนองคาย", "https://radio11.plathong.net/7040/;stream.mp3", "mp3", "240/ibestradio.15996324.png"));
        stationList.add(new Station("Fabulous 103.0 FM", "103.0 FM", "https://fabulous.thailandstreaming.net/fabulous.mp3", "mp3", "915/fabulous-1030-fm.1f76c2eb.jpg"));
        stationList.add(new Station("Muingtest Radio", "แพร่", "https://radio1.ohmi-design.com/8364/stream1", "mp3", "570/muingtest-radio.03d0da96.png"));
        stationList.add(new Station("Surat City Radio 91.0 FM", "91.0 FM", "https://a.hostpleng.cloud/8062/live.mp3", "mp3", "586/surat-city-radio-9100.d6be5197.png"));
        stationList.add(new Station("Youth FM 96.75 MHz", "96.75 FM", "https://a.hostpleng.cloud/9144/s", "mp3", "433/youth-fm-9675-mhz.88cd4099.png"));
        stationList.add(new Station("Konsurinradio", "ออนไลน์", "https://radio10.plathong.net/7230/;stream.mp3", "mp3", "063/konsurinradio.a62bc735.jpg"));
        stationList.add(new Station("PASSION FM 101 ลีลาลำปาง", "101.0 FM", "https://media.onair.one/8170/my/;", "aac", "712/passion-fm-101-liilaalampaang.c958cc1d.png"));
        stationList.add(new Station("Vr Radio 88.75", "88.7 FM", "https://a.hostpleng.cloud/9057/live.mp3", "mp3", "120/vr-radio-8875.9964b110.png"));
        stationList.add(new Station("Love FM Chiangmai 94.5 FM", "94.5 FM", "https://radio11.plathong.net/7142/;stream.mp3", "mp3", "118/love-fm-chiangmai-945-fm.d8339f0a.png"));
        stationList.add(new Station("บ้านใหม่ เรดิโอ FM93.50 Hatyai Radio", "93.5 FM", "https://radio10.plathong.net/7590/;stream.mp3", "mp3", "795/fm935-hatyai-radio.d06dda30.png"));
        stationList.add(new Station("สวท.ฝาง 89.25Mhz วิทยุออนไลน์ SBT Fang", "89.25 MHz", "https://radio-org-01-ott.prd.go.th/cmi_fm89_25", "mp3", "335/swthfaang-8925mhz-withyunailn-sbt-fang.8abba866.jpg"));
        stationList.add(new Station("Thare-Nongseng Radio 104.50MHz", "104.50 MHz", "https://radio10.plathong.net/7228/;stream.mp3", "mp3", "457/thare-nongseng-radio-10450mhz.72a34fa1.png"));
        stationList.add(new Station("NBT - Radio Thailand 92.5 FM", "92.5 FM", "https://radio-org-01-ott.prd.go.th/bkk_fm92_5", "mp3", "348/nbt-radio-thailand-925-fm.6f107c65.png"));
        stationList.add(new Station("สถานีวิทยุไอเอฟเอ็ม แพร่ FM 98.50 MHz", "98.5 FM", "https://radio1.ohmi-design.com/9808/stream1", "mp3", "683/sthaaniiwithyuaiefem-aephr-fm-9725-mhz.d3bf3fd4.jpg"));
        stationList.add(new Station("BKK.FM", "ออนไลน์", "https://rsas.bkk.fm/radio", "aac", "ftnqxpw4uzeh.jpg"));
        stationList.add(new Station("Metro Phuket", "ออนไลน์", "https://s3.free-shoutcast.com/stream/18100", "mp3", "333/metro-phuket.cbf8019a.png"));
        stationList.add(new Station("Radio Samui Online", "ออนไลน์", "https://stream.mixadance.fm/radiosamui", "aac", "68PUzcCK6x.jpg"));
        stationList.add(new Station("Nonnoimusic", "นนทบุรี", "https://radio9.plathong.net/7264/;stream.mp3", "mp3", "539/nonnoimusic.5010cc81.jpg"));
        stationList.add(new Station("Radio KhonKaen", "99.5 FM", "https://radio-org-01-ott.prd.go.th/kkn_fm99_50", "mp3", "510/radio-khonkaen.4066314c.png"));
        stationList.add(new Station("สถานีวิทยุส่วนภูมิภาค MCOT Radio แพร่", "ออนไลน์", "https://lb-media.mcot.net/RegionRadio/Phrae.stream_aac/playlist.m3u8", "hls", "256/sthaaniiwithuyswnphuumiphaakh-mcot-radio-aephr.28c0ba1b.png"));
        stationList.add(new Station("Fab Radio", "102.5 FM", "https://4146.radio2.thzhost.com/;?type=http%26nocache%3D1188432", "mp3", "363/fab-radio.837982a0.png"));
        stationList.add(new Station("แม่คำมี FM 88.75 MHZ. แพร่", "88.7 FM", "https://radio1.ohmi-design.com/9056/stream1", "mp3", "682/aemkhammii-fm-8875-mhz-aephr.2388b096.png"));
        stationList.add(new Station("Gift Angel Radio", "95.5 MHz", "https://streaming1.zimple.cloud/stream/4022/;", "mp3", "428/gift-angel-radio.eac0f94a.png"));
        stationList.add(new Station("DOH Radio Online", "ออนไลน์", "https://listen.radioking.com/radio/914961/stream/985876", "mp3", "157/doh-radio-online.5f36b931.jpg"));
        stationList.add(new Station("Very Radio", "94.5 FM", "https://cdn-th2.livestreaming.in.th/shoutcast/8505", "mp3", "USymFqfdNt.jpg"));
        stationList.add(new Station("ทภ.3 เชียงใหม่ FM 101.50 MHz Region 3 Chiang Mai", "101.5 FM", "https://radio.servradio.com/8606/;", "mp3", "660/thph3-echiiyngaihm-fm-10150-mhz-region-3-chiang-mai.2a2e982a.png"));
        stationList.add(new Station("GBN US Channel", "ออนไลน์", "https://us.gbnus.com/live/dhamma_low/playlist.m3u8", "hls", "961/gbn-us-channel.59421bc2.png"));
        stationList.add(new Station("ทภ.3 แพร่ FM 103.50 (Area 3 Phrae FM)", "103.50 FM", "https://radio.servradio.com/9066/;", "mp3", "527/thph3-aephr-fm-10350-area-3-phrae-fm.558e1bd7.png"));
        stationList.add(new Station("KCSRADIO อุบลราชธานี FM 102.00 MHz", "102.00 MHz", "https://radio.servradio.com/9456/;", "mp3", "524/kcsradio-ublraachthaanii-fm-10200-mhz.558e1bd7.png"));
        stationList.add(new Station("Pleng4load.com", "ออนไลน์", "https://radio14.plathong.net/7002/;stream.mp3", "mp3", "b7cl42qng9kj.png"));
        stationList.add(new Station("KCS Radio ชัยภูมิ FM 102.00 MHz", "102.00 MHz", "https://radio.servradio.com/9430/;", "mp3", "526/kcs-radio-chayphuumi-fm-10200-mhz.558e1bd7.png"));
        stationList.add(new Station("ตรภ.5 ลำปาง FM 91.50 MHz Lampang FM", "91.50 MHz", "https://radio.servradio.com/9366/;", "mp3", "658/trph5-lampaang-fm-9150-mhz-lampang-fm.2a2e982a.png"));
        stationList.add(new Station("นรด.เชียงราย FM 90.75 MHz Chiang Rai Student FM", "90.75 MHz", "https://radio.servradio.com/9468/;", "mp3", "661/nrdechiiyngraay-fm-9075-mhz-chiang-rai-student-fm.2a2e982a.png"));
        stationList.add(new Station("KCS Radio ภูเก็ต FM 89.00 MHz", "89.00 MHz", "https://radio.servradio.com/9432/;", "mp3", "523/kcsradio-phuuekt-fm-8900-mhz.558e1bd7.png"));
        stationList.add(new Station("BTU Radio", "ออนไลน์", "https://stream.zeno.fm/knt9oytxsluuv", "mp3", "337/bturadio.99bb3504.png"));
        stationList.add(new Station("ตรภ.5 เชียงราย FM 92.75 MHz Chiang Rai", "92.75 MHz", "https://radio.servradio.com/8402/;", "mp3", "659/trph5-echiiyngraay-fm-9275-mhz-chiang-rai.2a2e982a.png"));
        stationList.add(new Station("รส.3 ลำพูน FM 105.0 MHz Radio 3 Lamphun FM", "105.0 MHz", "https://radio.servradio.com/8612/;", "mp3", "663/rs3-lamphuun-fm-1050-mhz-radio-3-lamphun-fm.2a2e982a.png"));
        stationList.add(new Station("KCS Radio นราธิวาส FM 96.00 MHz", "96.00 MHz", "https://radio.servradio.com/9428/;", "mp3", "521/kcs-radio-nraathiwaas-fm-9600-mhz.558e1bd7.png"));
        stationList.add(new Station("VPSTHAI Radio", "ออนไลน์", "https://radio.vpsthai.net/proxy/vpsthai/stream", "mp3", "zv5EHubFt3.png"));
        stationList.add(new Station("KCS Radio ขอนแก่น FM 98.50 MHz", "98.50 MHz", "https://radio.servradio.com/9424/;", "mp3", "525/kcs-radio-khnaekn-fm-9850-mhz.558e1bd7.png"));
        stationList.add(new Station("Ice Radio 94.5 FM แพร่", "94.5 FM", "https://radio.icemedia.in.th/;stream.mp3", "mp3", "176/ice-radio-945-fm-aephr.9df9a436.jpg"));
        stationList.add(new Station("Latitude 9.51", "ออนไลน์", "https://stream.radio.co/s1b3c0739c/listen", "mp3", "519/latitude-951.6a3ad349.png"));
        stationList.add(new Station("นรด.กทม. AM 747 KHz NRD Bangkok", "747 KHz", "https://radio.servradio.com/9368/;", "mp3", "664/nrdkthm-am-747-khz-nrd-bangkok.2a2e982a.png"));
        stationList.add(new Station("Fat 93 Radio เชียงราย", "93.0 FM", "https://radio.vps.in.th/listen/s29e3eee3/radio.mp3", "mp3", "246/fat-93-radio-echiiyngraay.2f9f2388.png"));
    }

    @Override
    protected void onDestroy() {
        // ตรวจสอบว่าแอปเปิดเครื่องเล่นอยู่หรือไม่ หากยังเชื่อมต่ออยู่ให้สั่งหยุดและปิด Service
        if (mediaController != null) {
            mediaController.stop();
            mediaController.release();
        }
        super.onDestroy();
    }
}
