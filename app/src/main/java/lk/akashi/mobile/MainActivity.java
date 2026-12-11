package lk.akashi.mobile;

import android.Manifest;
import android.os.Bundle;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.util.TypedValue;
import androidx.appcompat.app.AppCompatActivity;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;
import androidx.activity.result.ActivityResultLauncher;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class MainActivity extends AppCompatActivity {
    private EditText ipInput, pinInput;
    private TextView status, lastScan;
    private Button connectButton, scanButton;
    private String baseUrl = "";
    private String cookie = "";
    private boolean connected = false;
    private ActivityResultLauncher<ScanOptions> barcodeLauncher;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        barcodeLauncher = registerForActivityResult(new ScanContract(), result -> {
            if (result.getContents() != null) submitBarcode(result.getContents());
            else setStatus("Scan cancelled. Tap Scan Product to try again.");
        });
        buildUi();
        handleSharedText(getIntent());
    }

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }
    private TextView text(String value, int size, boolean bold) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
        t.setTextColor(0xff172033); if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD); return t;
    }
    private void buildUi() {
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true);
        LinearLayout page = new LinearLayout(this); page.setOrientation(LinearLayout.VERTICAL); page.setPadding(dp(18),dp(18),dp(18),dp(24)); page.setBackgroundColor(0xffeef2f7);
        TextView title=text("AKASHI ENTERPRISES",23,true); title.setTextColor(0xffffffff); title.setPadding(dp(16),dp(20),dp(16),dp(4));
        TextView subtitle=text("MOBILE PRODUCT SCANNER",13,true); subtitle.setTextColor(0xffdbeafe); subtitle.setPadding(dp(16),0,dp(16),dp(18));
        LinearLayout banner=new LinearLayout(this); banner.setOrientation(LinearLayout.VERTICAL); banner.setBackgroundColor(0xff172033); banner.addView(title); banner.addView(subtitle); page.addView(banner);
        page.addView(gap(12));
        page.addView(text("Connect to your shop computer",18,true));
        ipInput=new EditText(this); ipInput.setSingleLine(true); ipInput.setText("http://192.168.1.100:8765"); ipInput.setHint("http://PC-IP-ADDRESS:8765"); ipInput.setInputType( android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_VARIATION_URI); page.addView(ipInput,match());
        pinInput=new EditText(this); pinInput.setSingleLine(true); pinInput.setHint("6-digit Akashi PIN"); pinInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD); page.addView(pinInput,match());
        connectButton=button("CONNECT TO AKASHI"); connectButton.setOnClickListener(v->connect()); page.addView(connectButton,match());
        page.addView(gap(16));
        scanButton=button("SCAN QR / BARCODE"); scanButton.setEnabled(false); scanButton.setOnClickListener(v->startScan()); page.addView(scanButton,match());
        lastScan=text("Scanned product: none yet",15,false); lastScan.setPadding(dp(4),dp(12),dp(4),dp(8)); page.addView(lastScan);
        status=text("Not connected. Connect your phone and shop PC to the same Wi-Fi, then enter the PC IP and PIN.",14,false); status.setPadding(dp(12),dp(12),dp(12),dp(12)); status.setBackgroundColor(0xffdbeafe); page.addView(status,match());
        TextView note=text("Find the PC IPv4 address with Windows CMD > ipconfig. Use the IPv4 address and port 8765. The shop PC must have Akashi open and Mobile Scan Inbox running.",12,false); note.setPadding(dp(4),dp(14),dp(4),0); page.addView(note);
        scroll.addView(page); setContentView(scroll);
    }
    private View gap(int h){ View v=new View(this); v.setLayoutParams(new LinearLayout.LayoutParams(1,dp(h))); return v; }
    private LinearLayout.LayoutParams match(){ return new LinearLayout.LayoutParams(-1,-2); }
    private Button button(String label){ Button b=new Button(this); b.setText(label); b.setAllCaps(false); b.setTextSize(16); return b; }
    private void setStatus(String s){ runOnUiThread(()->status.setText(s)); }

    private void connect() {
        String raw=ipInput.getText().toString().trim();
        if(raw.isEmpty()){setStatus("Enter your shop PC IP address and port 8765.");return;}
        if(!raw.startsWith("http://") && !raw.startsWith("https://")) raw="http://"+raw;
        while(raw.endsWith("/")) raw=raw.substring(0,raw.length()-1);
        if(!raw.matches("https?://[^/ :]+(:[0-9]{1,5})?")){setStatus("Invalid address. Example: http://192.168.1.20:8765");return;}
        if(!raw.matches(".*:[0-9]+$")) raw += ":8765";
        baseUrl=raw;
        String pin=pinInput.getText().toString().trim();
        if(pin.length()!=6){setStatus("Enter the 6-digit PIN displayed in Akashi Mobile Scan Inbox.");return;}
        connectButton.setEnabled(false); setStatus("Connecting to shop computer..."); final String finalPin=pin;
        new Thread(()->{
            HttpURLConnection c=null;
            try {
                URL u=new URL(baseUrl+"/api/unlock"); c=(HttpURLConnection)u.openConnection(); c.setRequestMethod("POST"); c.setConnectTimeout(6000); c.setReadTimeout(8000); c.setDoOutput(true); c.setRequestProperty("Content-Type","application/json; charset=utf-8");
                byte[] data=new JSONObject().put("pin",finalPin).toString().getBytes(StandardCharsets.UTF_8); c.getOutputStream().write(data);
                int code=c.getResponseCode(); InputStream in=code<400?c.getInputStream():c.getErrorStream(); String body=read(in);
                if(code<200||code>=300) throw new Exception(parseError(body,"Connection failed (HTTP "+code+")"));
                String set=c.getHeaderField("Set-Cookie"); if(set==null) throw new Exception("Connected response did not provide an access session.");
                cookie=set.split(";",2)[0]; connected=true;
                runOnUiThread(()->{connectButton.setEnabled(true);scanButton.setEnabled(true);setStatus("Connected to Akashi at "+baseUrl+". You can scan products now.");hideKeyboard();});
            } catch(Exception e){connected=false;runOnUiThread(()->{connectButton.setEnabled(true);scanButton.setEnabled(false);setStatus("Cannot connect: "+e.getMessage()+"\nCheck the PC IP, PIN, Wi-Fi and Windows Firewall.");});}
            finally {if(c!=null)c.disconnect();}
        }).start();
    }
    private String read(InputStream in)throws Exception{ if(in==null)return ""; BufferedReader r=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8));StringBuilder b=new StringBuilder();String s;while((s=r.readLine())!=null)b.append(s);r.close();return b.toString(); }
    private String parseError(String body,String fallback){try{return new JSONObject(body).optString("error",fallback);}catch(Exception e){return fallback;}}
    private void hideKeyboard(){try{((InputMethodManager)getSystemService(Context.INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(pinInput.getWindowToken(),0);}catch(Exception ignored){}}

    private void startScan(){
        if(!connected){setStatus("Connect to Akashi first.");return;}
        ScanOptions options=new ScanOptions(); options.setPrompt("Point the camera at a product barcode or QR code"); options.setBeepEnabled(true); options.setOrientationLocked(true); options.setCaptureActivity(com.journeyapps.barcodescanner.CaptureActivity.class); options.setDesiredBarcodeFormats(ScanOptions.ALL_CODE_TYPES); barcodeLauncher.launch(options);
    }
    private void submitBarcode(String code){
        lastScan.setText("Scanned product: "+code); scanButton.setEnabled(false); setStatus("Sending code to Akashi and looking up product...");
        new Thread(()->{
            HttpURLConnection c=null;
            try{
                URL u=new URL(baseUrl+"/api/scan"); c=(HttpURLConnection)u.openConnection(); c.setRequestMethod("POST"); c.setConnectTimeout(8000); c.setReadTimeout(15000); c.setDoOutput(true); c.setRequestProperty("Content-Type","application/json; charset=utf-8"); c.setRequestProperty("Cookie",cookie);
                byte[] data=new JSONObject().put("barcode",code).toString().getBytes(StandardCharsets.UTF_8); c.getOutputStream().write(data);
                int statusCode=c.getResponseCode(); InputStream in=statusCode<400?c.getInputStream():c.getErrorStream(); String body=read(in);
                if(statusCode<200||statusCode>=300) throw new Exception(parseError(body,"Send failed (HTTP "+statusCode+")"));
                JSONObject obj=new JSONObject(body); JSONObject product=obj.optJSONObject("product"); String name=product==null?"Barcode received":product.optString("title","Barcode received"); String brand=product==null?"":product.optString("brand","");
                runOnUiThread(()->{scanButton.setEnabled(true);setStatus("Sent successfully to the shop PC Mobile Scan Inbox.\n"+name+(brand.isEmpty()?"":"\nBrand: "+brand)+"\nReview and add it to inventory on the PC.");});
            }catch(Exception e){runOnUiThread(()->{scanButton.setEnabled(true);setStatus("Could not send scan: "+e.getMessage());});}
            finally{if(c!=null)c.disconnect();}
        }).start();
    }
    private void handleSharedText(Intent intent){ if(intent==null)return; if(Intent.ACTION_SEND.equals(intent.getAction())&&"text/plain".equals(intent.getType())){String shared=intent.getStringExtra(Intent.EXTRA_TEXT);if(shared!=null&&!shared.trim().isEmpty()){lastScan.setText("Shared from Google Lens: "+shared);setStatus("Product text received from Android Share. Connect to Akashi, then use the text as a scanned code or product reference.");}} }
    @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);handleSharedText(intent);}
}
