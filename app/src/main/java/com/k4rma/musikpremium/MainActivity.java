package com.k4rma.musikpremium;

import android.app.*;
import android.os.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import org.json.*;
import java.util.*;
import java.net.HttpURLConnection;
import java.text.SimpleDateFormat;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.SetOptions;

public class MainActivity extends Activity {
    private final int BG = Color.rgb(10,10,15), PANEL = Color.rgb(25,25,35);
    private final int PURPLE = Color.rgb(183,154,255), MUTED = Color.rgb(160,160,178);
    private LinearLayout root, content, dynamicBar;
    private TextView dynamicTitle, dynamicSub, streakText;
    private MediaPlayer player;
    private Handler handler = new Handler();
    private Runnable ticker;
    private ArrayList<Track> tracks = new ArrayList<>();
    private ArrayList<Track> onlineTracks = new ArrayList<>();
    private boolean catalogLoading = false;
    private boolean catalogLoaded = false;
    private String catalogError = "";
    private String currentPage = "Home";
    private String searchQuery = "";
    private static final String JAMENDO_CLIENT_ID = "709fa152"; // public read-API test ID only; replace with your own registered ID before release
    private ArrayList<String> playlists = new ArrayList<>();
    private HashMap<String, ArrayList<Integer>> playlistTracks = new HashMap<>();
    private int currentTrack = -1;
    private FirebaseAuth auth;
    private FirebaseFirestore db;
    private boolean firebaseReady = false;
    private boolean guest = true;
    private String userMode = "Guest";
    private int listenedToday = 0, streakDays = 0;
    private String todayKey;
    private static final int PICK_AUDIO = 42;

    static class Track {
        String title, uri;
        Track(String t, String u) { title=t; uri=u; }
    }

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        loadData();
        try {
            FirebaseApp.initializeApp(this);
            auth = FirebaseAuth.getInstance();
            db = FirebaseFirestore.getInstance();
            firebaseReady = true;
            FirebaseUser current = auth.getCurrentUser();
            if (current != null) {
                guest = false;
                userMode = current.getDisplayName() != null && !current.getDisplayName().trim().isEmpty()
                    ? current.getDisplayName() : current.getEmail();
                saveUserProfile(current);
                showMain("Home");
            } else showWelcome();
        } catch (Exception e) {
            firebaseReady = false;
            showWelcome();
            toast("Firebase belum siap. Periksa konfigurasi Firebase.");
        }
    }

    private void loadData() {
        android.content.SharedPreferences p = getSharedPreferences("musik_premium", MODE_PRIVATE);
        todayKey = new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date());
        String savedDay = p.getString("day", "");
        listenedToday = savedDay.equals(todayKey) ? p.getInt("seconds",0) : 0;
        streakDays = p.getInt("streak",0);
        try {
            JSONArray a = new JSONArray(p.getString("tracks","[]"));
            for(int i=0;i<a.length();i++){
                JSONObject o=a.getJSONObject(i);
                tracks.add(new Track(o.getString("title"),o.getString("uri")));
            }
            JSONArray q = new JSONArray(p.getString("playlists","[]"));
            for(int i=0;i<q.length();i++) playlists.add(q.getString(i));
            JSONObject map = new JSONObject(p.getString("playlist_tracks","{}"));

Iterator<String> keys = map.keys();

while(keys.hasNext()) {
    String key = keys.next();

    JSONArray ids = map.getJSONArray(key);
    ArrayList<Integer> values = new ArrayList<>();

    for(int j = 0; j < ids.length(); j++) {
        values.add(ids.getInt(j));
    }

    playlistTracks.put(key, values);
}
        } catch(Exception ignored) {}
    }

    private void saveData() {
        try {
            JSONArray a = new JSONArray();
            for(Track t:tracks){ JSONObject o=new JSONObject(); o.put("title",t.title); o.put("uri",t.uri); a.put(o); }
            JSONArray q = new JSONArray(); for(String s:playlists) q.put(s);
            JSONObject map = new JSONObject();
            for(String key : playlistTracks.keySet()) {
                JSONArray ids = new JSONArray();
                for(Integer id : playlistTracks.get(key)) ids.put(id);
                map.put(key, ids);
            }
            getSharedPreferences("musik_premium",MODE_PRIVATE).edit()
                .putString("tracks",a.toString()).putString("playlists",q.toString())
                .putString("playlist_tracks",map.toString())
                .putString("day",todayKey).putInt("seconds",listenedToday).putInt("streak",streakDays).apply();
        } catch(Exception ignored) {}
    }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(radius); return d;
    }
    private TextView text(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD); return t;
    }
    private LinearLayout column() { LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    private LinearLayout row() { LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
    private void pad(View v,int a) { v.setPadding(a,a,a,a); }
    private TextView button(String label, Runnable action) {
        TextView b=text(label,14,Color.WHITE,true); b.setGravity(Gravity.CENTER); b.setPadding(16,14,16,14);
        b.setBackground(shape(PANEL,24)); b.setOnClickListener(v->action.run()); return b;
    }
    private void showWelcome() {
        root=column(); root.setBackgroundColor(BG); root.setPadding(24,50,24,24); setContentView(root);
        TextView brand=text("MUSIK PREMIUM",28,Color.WHITE,true); brand.setGravity(Gravity.CENTER);
        root.addView(brand);
        TextView sub=text("YOUR MUSIC. YOUR WORLD.",11,MUTED,true); sub.setGravity(Gravity.CENTER);
        root.addView(sub);
        Space sp=new Space(this); root.addView(sp,new LinearLayout.LayoutParams(1,42));
        TextView desc=text("Masuk untuk menyimpan koleksi dan playlist kamu.",15,Color.WHITE,false); desc.setGravity(Gravity.CENTER);
        root.addView(desc);
        addGap(root,22);
        root.addView(button("Lanjut dengan Email",()->emailDialog()));
        addGap(root,12);
        root.addView(button("Lanjut dengan Google",()->googleSignInSetupInfo()));
        addGap(root,12);
        TextView guestBtn=button("Masuk sebagai Guest",()->{guest=true;userMode="Guest";showMain("Home");});
        guestBtn.setBackground(shape(Color.rgb(54,43,78),24)); root.addView(guestBtn);
        addGap(root,28);
        TextView credit=text("CREATED & DEVELOPED BY\nK4RMA HANDSOME",12,MUTED,true); credit.setGravity(Gravity.CENTER);
        root.addView(credit);
    }
    private void emailDialog() {
        if (!firebaseReady || auth == null) { toast("Firebase belum siap. Periksa google-services.json dan Gradle."); return; }
        LinearLayout box=column(); EditText email=new EditText(this); email.setHint("Email"); email.setInputType(33);
        EditText pass=new EditText(this); pass.setHint("Password"); pass.setInputType(129);
        box.addView(email); box.addView(pass);
        new AlertDialog.Builder(this).setTitle("Akun MUSIK PREMIUM").setView(box)
            .setPositiveButton("Masuk",(d,w)->authenticateEmail(email.getText().toString().trim(), pass.getText().toString(), false))
            .setNeutralButton("Daftar",(d,w)->authenticateEmail(email.getText().toString().trim(), pass.getText().toString(), true))
            .setNegativeButton("Batal",null).show();
    }

    private void authenticateEmail(String email, String password, boolean create) {
        if (email.isEmpty() || password.length() < 6) { toast("Masukkan email valid dan password minimal 6 karakter."); return; }
        if (create) auth.createUserWithEmailAndPassword(email,password).addOnCompleteListener(this, task -> {
            if (task.isSuccessful()) onFirebaseLogin(task.getResult().getUser()); else toast(firebaseError(task.getException()));
        });
        else auth.signInWithEmailAndPassword(email,password).addOnCompleteListener(this, task -> {
            if (task.isSuccessful()) onFirebaseLogin(task.getResult().getUser()); else toast(firebaseError(task.getException()));
        });
    }

    private void onFirebaseLogin(FirebaseUser user) {
        if (user == null) { toast("Login gagal."); return; }
        guest=false; userMode=(user.getDisplayName()!=null && !user.getDisplayName().trim().isEmpty()) ? user.getDisplayName() : user.getEmail();
        saveUserProfile(user); showMain("Home"); toast("Berhasil masuk.");
    }

    private void saveUserProfile(FirebaseUser user) {
        if (db==null || user==null) return;
        HashMap<String,Object> profile=new HashMap<>(); profile.put("uid",user.getUid());
        profile.put("email",user.getEmail()==null?"":user.getEmail());
        profile.put("displayName",user.getDisplayName()==null?"":user.getDisplayName());
        profile.put("createdAt",FieldValue.serverTimestamp());
        db.collection("users").document(user.getUid()).set(profile,SetOptions.merge())
            .addOnFailureListener(e->toast("Profil belum tersimpan: "+firebaseError(e)));
    }

    private void googleSignInSetupInfo() {
        toast("Google Login perlu Web Client ID dan SHA-1 dari Firebase Console.");
        new AlertDialog.Builder(this).setTitle("Persiapan Google Sign-In")
            .setMessage("Tambahkan SHA-1 aplikasi pada Firebase Project settings → Your apps → Android app. Pastikan provider Google aktif, unduh ulang google-services.json, lalu Google Sign-In dapat diaktifkan.")
            .setPositiveButton("Mengerti",null).show();
    }

    private String firebaseError(Exception e) { return (e==null || e.getMessage()==null) ? "Terjadi kesalahan Firebase." : e.getMessage(); }

    private void addGap(LinearLayout l,int h){ Space s=new Space(this); l.addView(s,new LinearLayout.LayoutParams(1,h)); }

    private void showMain(String page) {
        currentPage = page;
        root=column(); root.setBackgroundColor(BG); setContentView(root);
        LinearLayout top=column(); top.setPadding(20,20,20,10); root.addView(top);
        LinearLayout head=row(); TextView title=text("MUSIK PREMIUM",21,Color.WHITE,true);
        head.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        TextView profile=text(userMode,12,PURPLE,true); head.addView(profile); top.addView(head);
        dynamicBar=row(); dynamicBar.setPadding(14,10,14,10); dynamicBar.setBackground(shape(Color.rgb(36,31,49),30));
        dynamicTitle=text("♫  Belum ada musik diputar",12,Color.WHITE,true);
        dynamicSub=text("Mini Player",10,MUTED,false);
        LinearLayout labels=column(); labels.addView(dynamicTitle); labels.addView(dynamicSub);
        dynamicBar.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
        TextView play=text("▶",20,Color.WHITE,true); dynamicBar.addView(play);
        dynamicBar.setOnClickListener(v->{if(currentTrack>=0)togglePlayback();});
        LinearLayout.LayoutParams dp=new LinearLayout.LayoutParams(-1,-2); dp.topMargin=14; top.addView(dynamicBar,dp);
        ScrollView scroll=new ScrollView(this); content=column(); content.setPadding(20,18,20,24); scroll.addView(content);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        if(page.equals("Home")) homePage();
        else if(page.equals("Search")) searchPage();
        else if(page.equals("Library")) libraryPage();
        else if(page.equals("Streak")) streakPage();
        else settingsPage();
        LinearLayout nav=row(); nav.setPadding(8,8,8,8); nav.setBackgroundColor(Color.rgb(17,17,24));
        String[] names={"Home","Search","Library","Streak","Settings"};
        for(String n:names){ TextView b=text(n,11,page.equals(n)?PURPLE:MUTED,true); b.setGravity(Gravity.CENTER);
            nav.addView(b,new LinearLayout.LayoutParams(0,54,1)); b.setOnClickListener(v->showMain(n)); }
        root.addView(nav);
    }
    private void section(String s){ TextView t=text(s,18,Color.WHITE,true); LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=12;content.addView(t,p); }
    private void card(String title,String subtitle,Runnable action){
        LinearLayout c=column(); c.setPadding(16,15,16,15); c.setBackground(shape(PANEL,22));
        c.addView(text(title,15,Color.WHITE,true)); TextView st=text(subtitle,12,MUTED,false);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=5;c.addView(st,p);
        LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.bottomMargin=10;content.addView(c,cp);
        c.setOnClickListener(v->action.run());
    }
    private void homePage(){
        if(!catalogLoaded && !catalogLoading) loadJamendoCatalog("");
        TextView hi=text("Dengarkan musik favoritmu.",23,Color.WHITE,true); content.addView(hi);
        addGap(content,6); content.addView(text("Katalog otomatis akan tampil setelah provider musik berlisensi dihubungkan.",13,MUTED,false));
        addGap(content,20);
        LinearLayout actions=row();
        TextView add=button("＋ Tambah Musik",()->pickAudio());
        actions.addView(add,new LinearLayout.LayoutParams(0,-2,1));
        TextView make=button("＋ Playlist",()->createPlaylist());
        LinearLayout.LayoutParams mp=new LinearLayout.LayoutParams(0,-2,1);mp.leftMargin=10;actions.addView(make,mp);
        content.addView(actions);
        addGap(content,24); section("Rekomendasi online");
        if(catalogLoading) card("Memuat katalog musik…","Mengambil daftar lagu dari katalog Jamendo.",()->{});
        else if(!catalogError.isEmpty()) card("Katalog belum tersedia",catalogError,()->loadJamendoCatalog(""));
        else if(onlineTracks.isEmpty()) card("Katalog belum memuat lagu","Periksa koneksi internet atau konfigurasi API.",()->loadJamendoCatalog(""));
        else for(int i=0;i<Math.min(12,onlineTracks.size());i++){
            final int ix=i;
            card("♫  "+onlineTracks.get(i).title,"Jamendo • tekan untuk memutar",()->playOnlineTrack(ix));
        }
        addGap(content,18); section("Baru ditambahkan");
        if(tracks.isEmpty()) card("Belum ada lagu lokal","Pilih file audio dari perangkat untuk mulai mendengarkan.",()->pickAudio());
        else for(int i=Math.max(0,tracks.size()-4);i<tracks.size();i++){ final int ix=i; card("♫  "+tracks.get(i).title,"Musik dari perangkat",()->playTrack(ix));}
        addGap(content,12); section("Playlist kamu");
        if(playlists.isEmpty()) card("Buat playlist pertama","Koleksi lagu pilihanmu dalam satu tempat.",()->createPlaylist());
        else for(String p:playlists) card("▤  "+p,"Playlist tersimpan di perangkat ini",()->managePlaylist(p));
        addGap(content,14);
        card("Chat Admin","Telegram @K4RMAREAL",()->openTelegram());
    }
    private void searchPage(){
        section("Cari musik");
        EditText search=new EditText(this); search.setSingleLine(true); search.setHint("Cari judul lagu atau artis");
        search.setTextColor(Color.WHITE); search.setHintTextColor(MUTED); search.setBackground(shape(PANEL,18)); search.setText(searchQuery); content.addView(search);
        addGap(content,14);
        TextView note=text("Cari katalog online dan lagu dari perangkat. Katalog online menggunakan Jamendo; konten mengikuti lisensi masing-masing kreator.",12,MUTED,false);content.addView(note);
        addGap(content,16);
        renderOnlineSearchResults();
        search.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int st,int c,int a){}
            public void onTextChanged(CharSequence s,int start,int before,int count){
                for(int i=content.getChildCount()-1;i>=3;i--)content.removeViewAt(i);
                String query=s.toString().trim(); searchQuery=query;
                for(int i=0;i<tracks.size();i++){Track t=tracks.get(i);if(t.title.toLowerCase().contains(query.toLowerCase())){final int ix=i;card(t.title,"Lagu dari perangkat • tekan untuk putar",()->playTrack(ix));}}
                if(query.length()>=2) loadJamendoCatalog(query);
                else if(query.isEmpty()) loadJamendoCatalog("");
            }
            public void afterTextChanged(android.text.Editable e){}
        });
    }
    private void libraryPage(){
        section("Library");
        content.addView(button("＋ Tambahkan file musik",()->pickAudio()));
        addGap(content,18); section("Lagu kamu");
        if(tracks.isEmpty())card("Library masih kosong","Tambahkan file audio dari perangkat.",()->pickAudio());
        else for(int i=0;i<tracks.size();i++){final int ix=i;card("♫  "+tracks.get(i).title,"Putar lagu",()->playTrack(ix));}
        addGap(content,16); section("Playlist");
        content.addView(button("＋ Buat playlist",()->createPlaylist()));
        for(String p:playlists)card(p,"Playlist pribadi • lokal",()->managePlaylist(p));
    }
    private void streakPage(){
        section("Daily Streak");
        LinearLayout c=column();c.setPadding(22,22,22,22);c.setBackground(shape(Color.rgb(44,32,27),24));
        TextView fire=text("🔥",38,Color.WHITE,true);fire.setGravity(Gravity.CENTER);c.addView(fire);
        TextView days=text(streakDays+" HARI",30,Color.WHITE,true);days.setGravity(Gravity.CENTER);c.addView(days);
        TextView mins=text((listenedToday/60)+" / 10 menit hari ini",14,Color.rgb(255,190,130),true);mins.setGravity(Gravity.CENTER);c.addView(mins);
        content.addView(c);addGap(content,16);
        content.addView(text("Streak bertambah setelah kamu mendengarkan musik selama minimal 10 menit dalam satu hari. Penghitungan berjalan saat pemutar aktif.",13,MUTED,false));
    }
    private void settingsPage(){
        section("Pengaturan");
        card("Akun: "+userMode,guest?"Guest tidak dapat membuat playlist.":"Ketuk untuk keluar dari akun.",()->accountAction());
        card("Chat Admin","Hubungi @K4RMAREAL di Telegram",()->openTelegram());
        card("About MUSIK PREMIUM","Created & Developed by K4RMA HANDSOME",()->new AlertDialog.Builder(this).setTitle("MUSIK PREMIUM").setMessage("Created & Developed by K4RMA HANDSOME").setPositiveButton("OK",null).show());
        card("Status integrasi","Login email dan profil Firebase aktif. Google Sign-In, playlist publik lintas akun, dan background playback masih perlu tahap lanjutan.",()->toast("Firebase Auth email dan profil pengguna sudah terhubung."));
    }
    private void accountAction() {
        if (guest) { showWelcome(); return; }
        new AlertDialog.Builder(this).setTitle("Akun").setMessage("Keluar dari akun " + userMode + "?")
            .setPositiveButton("Keluar",(d,w)->{ if(auth!=null) auth.signOut(); guest=true; userMode="Guest"; showWelcome(); })
            .setNegativeButton("Batal",null).show();
    }

    private void pickAudio(){
        Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("audio/*");
        startActivityForResult(i,PICK_AUDIO);
    }
    @Override protected void onActivityResult(int req,int res,Intent data){
        super.onActivityResult(req,res,data);
        if(req==PICK_AUDIO && res==RESULT_OK && data!=null){
            Uri u=data.getData(); if(u==null)return;
            try{
                getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);
                String name="Audio";
                android.database.Cursor c=getContentResolver().query(u,null,null,null,null);
                if(c!=null){int ix=c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);if(c.moveToFirst()&&ix>=0)name=c.getString(ix);c.close();}
                tracks.add(new Track(name,u.toString()));saveData();showMain("Library");
            }catch(Exception e){toast("File tidak dapat ditambahkan.");}
        }
    }

    private void renderOnlineSearchResults() {
        section("Hasil katalog online");
        if(catalogLoading) {
            content.addView(text("Memuat hasil…",12,MUTED,false));
            return;
        }
        int shown=0;
        for(int i=0;i<onlineTracks.size();i++) {
            Track t=onlineTracks.get(i);
            if(searchQuery.isEmpty() || t.title.toLowerCase().contains(searchQuery.toLowerCase())) {
                final int ix=i;
                card(t.title,"Jamendo • tekan untuk memutar",()->playOnlineTrack(ix));
                shown++;
            }
        }
        if(shown==0) content.addView(text(catalogError.isEmpty()?"Belum ada hasil. Masukkan kata kunci minimal 2 karakter.":catalogError,12,MUTED,false));
    }

    private void loadJamendoCatalog(String query) {
        if(catalogLoading) return;
        catalogLoading = true;
        catalogError = "";
        new Thread(() -> {
            HttpURLConnection connection = null;
            try {
                String endpoint = "https://api.jamendo.com/v3.0/tracks/?client_id=" + JAMENDO_CLIENT_ID
                    + "&format=json&limit=20&order=popularity_total&audioformat=mp32"
                    + "&include=musicinfo" + (query == null || query.trim().isEmpty() ? "" : "&search=" + java.net.URLEncoder.encode(query.trim(), "UTF-8"));
                connection = (HttpURLConnection)new java.net.URL(endpoint).openConnection();
                connection.setConnectTimeout(12000);
                connection.setReadTimeout(15000);
                connection.setRequestMethod("GET");
                int code = connection.getResponseCode();
                if(code < 200 || code >= 300) throw new Exception("Server katalog merespons HTTP " + code);
                java.io.InputStream in = connection.getInputStream();
                java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
                byte[] buffer = new byte[4096]; int n;
                while((n=in.read(buffer))!=-1) out.write(buffer,0,n);
                in.close();
                JSONObject response = new JSONObject(out.toString("UTF-8"));
                JSONArray results = response.optJSONArray("results");
                ArrayList<Track> found = new ArrayList<>();
                if(results != null) {
                    for(int i=0;i<results.length();i++) {
                        JSONObject item=results.getJSONObject(i);
                        String name=item.optString("name","Track");
                        String artist=item.optString("artist_name","Unknown artist");
                        String audio=item.optString("audio","");
                        if(audio != null && audio.startsWith("http")) found.add(new Track(name+" — "+artist,audio));
                    }
                }
                runOnUiThread(() -> {
                    onlineTracks.clear(); onlineTracks.addAll(found);
                    catalogLoading=false; catalogLoaded=true;
                    catalogError=found.isEmpty()?"Tidak ada hasil audio untuk permintaan ini.":"";
                    if(root != null) showMain(currentPage);
                });
            } catch(Exception e) {
                runOnUiThread(() -> {
                    catalogLoading=false; catalogLoaded=true;
                    catalogError="Gagal memuat katalog. Periksa internet/API ID lalu coba lagi.";
                    if(root != null) showMain(currentPage);
                });
            } finally {
                if(connection!=null) connection.disconnect();
            }
        }).start();
    }

    private void playOnlineTrack(int index) {
        if(index < 0 || index >= onlineTracks.size()) return;
        Track t=onlineTracks.get(index);
        try {
            if(player!=null){player.release();player=null;}
            currentTrack=-1;
            player=new MediaPlayer();
            player.setDataSource(t.uri);
            player.setOnPreparedListener(mp->{mp.start();dynamicTitle.setText("♫  "+t.title);dynamicSub.setText("Streaming • Jamendo");startTicker();});
            player.setOnCompletionListener(mp->{stopTicker();dynamicTitle.setText("♫  Selesai diputar");});
            player.prepareAsync();
            dynamicTitle.setText("Memuat: "+t.title);
        } catch(Exception e) { toast("Tidak dapat memutar stream ini."); }
    }

    private void createPlaylist(){
        if(guest){new AlertDialog.Builder(this).setTitle("Perlu akun").setMessage("Login atau daftar untuk membuat playlist.").setPositiveButton("Login",(d,w)->showWelcome()).setNegativeButton("Batal",null).show();return;}
        EditText input=new EditText(this);input.setHint("Nama playlist");
        new AlertDialog.Builder(this).setTitle("Playlist baru").setView(input).setPositiveButton("Buat",(d,w)->{
            String n=input.getText().toString().trim();if(!n.isEmpty()){playlists.add(n);playlistTracks.put(n,new ArrayList<Integer>());saveData();createCloudPlaylist(n);showMain("Library");}
        }).setNegativeButton("Batal",null).show();
    }

    private void createCloudPlaylist(String name) {
        FirebaseUser user=auth==null?null:auth.getCurrentUser(); if(db==null || user==null) return;
        HashMap<String,Object> data=new HashMap<>(); data.put("ownerId",user.getUid()); data.put("name",name);
        data.put("visibility","private"); data.put("trackIds",new ArrayList<String>()); data.put("createdAt",FieldValue.serverTimestamp());
        db.collection("playlists").add(data).addOnSuccessListener(ref->toast("Playlist tersimpan ke akun Firebase."))
            .addOnFailureListener(e->toast("Playlist lokal tersimpan, cloud gagal: "+firebaseError(e)));
    }

    private void managePlaylist(String name) {
        if(tracks.isEmpty()) {
            new AlertDialog.Builder(this).setTitle(name)
                .setMessage("Belum ada lagu. Tambahkan file musik terlebih dahulu.")
                .setPositiveButton("Tambah musik",(d,w)->pickAudio())
                .setNegativeButton("Tutup",null).show();
            return;
        }
        ArrayList<Integer> chosen = playlistTracks.get(name);
        if(chosen == null) chosen = new ArrayList<>();
        final ArrayList<Integer> selected = new ArrayList<>(chosen);
        String[] labels = new String[tracks.size()];
        boolean[] checked = new boolean[tracks.size()];
        for(int i=0;i<tracks.size();i++) {
            labels[i] = tracks.get(i).title;
            checked[i] = selected.contains(i);
        }
        new AlertDialog.Builder(this).setTitle("Isi playlist: "+name)
            .setMultiChoiceItems(labels, checked, (dialog, which, isChecked) -> {
                if(isChecked) { if(!selected.contains(which)) selected.add(which); }
                else selected.remove(Integer.valueOf(which));
            })
            .setPositiveButton("Simpan",(d,w)->{
                playlistTracks.put(name,selected);
                saveData();
                showMain("Library");
                toast("Playlist diperbarui.");
            })
            .setNeutralButton("Putar pertama",(d,w)->{
                if(!selected.isEmpty()) playTrack(selected.get(0));
                else toast("Playlist masih kosong.");
            })
            .setNegativeButton("Batal",null).show();
    }

    private void playTrack(int index){
        try{
            if(player!=null){player.release();player=null;}
            currentTrack=index; player=new MediaPlayer();
            player.setDataSource(this,Uri.parse(tracks.get(index).uri));
            player.setOnPreparedListener(mp->{mp.start();updateMini();startTicker();toast("Memutar: "+tracks.get(index).title);});
            player.setOnCompletionListener(mp->{stopTicker();dynamicTitle.setText("♫  Selesai diputar");});
            player.prepareAsync();
            dynamicTitle.setText("Memuat: "+tracks.get(index).title);
        }catch(Exception e){toast("Tidak dapat memutar file ini.");}
    }
    private void togglePlayback(){
        if(player==null)return;
        if(player.isPlaying()){player.pause();stopTicker();dynamicSub.setText("Dijeda");}
        else{player.start();startTicker();dynamicSub.setText("Sedang diputar");}
    }
    private void updateMini(){
        if(currentTrack>=0){dynamicTitle.setText("♫  "+tracks.get(currentTrack).title);dynamicSub.setText("Sedang diputar • MUSIK PREMIUM");}
    }
    private void startTicker(){
        stopTicker();
        ticker=new Runnable(){public void run(){
            if(player!=null&&player.isPlaying()){
                listenedToday++;
                if(listenedToday>=600){
                    android.content.SharedPreferences p=getSharedPreferences("musik_premium",MODE_PRIVATE);
                    String last=p.getString("streak_day","");
                    if(!todayKey.equals(last)){
                        String yesterday = new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date(System.currentTimeMillis()-86400000L));
                        streakDays = last.equals(yesterday) ? streakDays + 1 : 1;
                        p.edit().putString("streak_day",todayKey).apply();
                    }
                }
                saveData();
                if(streakText!=null)streakText.setText((listenedToday/60)+" / 10 menit");
                handler.postDelayed(this,1000);
            }
        }};
        handler.postDelayed(ticker,1000);
    }
    private void stopTicker(){if(ticker!=null){handler.removeCallbacks(ticker);ticker=null;}}
    private void openTelegram(){
        try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://t.me/K4RMAREAL")));}
        catch(Exception e){toast("Telegram tidak tersedia.");}
    }
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    @Override protected void onDestroy(){stopTicker();if(player!=null){player.release();player=null;}super.onDestroy();}
}
