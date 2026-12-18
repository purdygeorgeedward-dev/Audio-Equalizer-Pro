package com.buddyapps.kokerqualizer;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import java.util.Locale;

/** Hidden overflow-menu lab: manual phase alignment of a repeating noise component. */
final class NoiseAlignmentDialog {
    static final int REQ_NOISE_MIC = 1410;
    private static NoiseAlignmentEngine active;
    private static Activity owner;
    private static boolean foreground, awaitingPermission, startWhenResumed;
    private static AlertDialog activeDialog;
    private static int pendingSeconds=NoiseAlignmentEngine.DEFAULT_CAPTURE_SECONDS;
    private static final int[] DURATIONS={3,6,10,15,20};
    private NoiseAlignmentDialog() {}

    static void stopActive() {
        NoiseAlignmentEngine previous=active;
        AlertDialog dialog=activeDialog;
        active=null; activeDialog=null; owner=null;
        foreground=false; awaitingPermission=false; startWhenResumed=false;
        if (previous!=null) previous.stop();
        if (dialog!=null) dialog.dismiss();
    }

    static void onPause(Activity act) {
        if (owner!=act) return;
        foreground=false;
        if (active!=null) active.stop();
        // Android can pause the activity while its microphone prompt is open.
        if (!awaitingPermission && !startWhenResumed) stopActive();
    }

    static void onResume(Activity act) {
        if (owner!=act) return;
        foreground=true;
        startPending();
    }

    static void onStop(Activity act) {
        if (owner==act) stopActive();
    }

    static void onMicPermission(Activity act, boolean granted) {
        if (owner!=act || !awaitingPermission || active==null) return;
        awaitingPermission=false;
        if (granted && allowed(act)) {
            startWhenResumed=true;
            startPending();
        } else {
            active.error=R.string.noise_mic_permission;
        }
    }

    private static void startPending() {
        if (startWhenResumed && foreground && active!=null && activeDialog!=null
                && activeDialog.isShowing()) {
            startWhenResumed=false;
            if (allowed(owner)) active.record(pendingSeconds);
            else active.error=R.string.noise_mic_permission;
        }
    }

    static void show(Activity act, int accent) {
        stopActive();
        NoiseAlignmentEngine eng=new NoiseAlignmentEngine(act);
        active=eng; owner=act; foreground=true;
        Handler main=new Handler(Looper.getMainLooper());
        int pad=ProTheme.dpi(act,16);
        LinearLayout content=new LinearLayout(act);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(pad,pad/2,pad,pad);
        ScrollView scroll=new ScrollView(act);
        scroll.addView(content);
        TextView note=label(act,act.getString(R.string.noise_experiment_note),13);
        content.addView(note);
        AlertDialog[] durationPicker={null};
        int[] selectedSeconds={NoiseAlignmentEngine.DEFAULT_CAPTURE_SECONDS};
        Button duration=button(act,R.string.noise_duration_title);
        duration.setText(act.getString(R.string.noise_duration_value,selectedSeconds[0]));
        content.addView(duration,new LinearLayout.LayoutParams(-1,-2));
        duration.setOnClickListener(v -> {
            if (eng.state!=NoiseAlignmentEngine.IDLE || awaitingPermission) return;
            CharSequence[] labels=new CharSequence[DURATIONS.length];
            int selected=0;
            for (int i=0; i<DURATIONS.length; i++) {
                labels[i]=act.getString(R.string.noise_duration_option,DURATIONS[i]);
                if (DURATIONS[i]==selectedSeconds[0]) selected=i;
            }
            durationPicker[0]=new AlertDialog.Builder(act).setTitle(R.string.noise_duration_title)
                    .setSingleChoiceItems(labels,selected,(picker,which) -> {
                        selectedSeconds[0]=DURATIONS[which];
                        duration.setText(act.getString(R.string.noise_duration_value,selectedSeconds[0]));
                        picker.dismiss();
                    }).setNegativeButton(android.R.string.cancel,null).show();
        });

        LinearLayout actions=row(act);
        Button record=button(act,R.string.noise_record), play=button(act,R.string.noise_play);
        Button stop=button(act,R.string.noise_stop);
        add(actions,record); add(actions,play); add(actions,stop);
        content.addView(actions);
        TextView status=label(act,act.getString(R.string.noise_idle),13);
        content.addView(status);
        Scope scope=new Scope(act,eng,accent);
        scope.setContentDescription(act.getString(R.string.noise_scope_desc));
        content.addView(scope,new LinearLayout.LayoutParams(-1,ProTheme.dpi(act,136)));
        TextView legend=label(act,act.getString(R.string.noise_legend),12);
        content.addView(legend);
        TextView phase=label(act,"",16);
        phase.setGravity(Gravity.CENTER);
        content.addView(phase);
        LinearLayout coarse=row(act);
        Button minusMs=button(act,R.string.noise_minus_ms), plusMs=button(act,R.string.noise_plus_ms);
        add(coarse,minusMs); add(coarse,plusMs);
        content.addView(coarse);
        LinearLayout fine=row(act);
        Button minus=button(act,R.string.noise_minus_sample), reset=button(act,R.string.noise_reset);
        Button plus=button(act,R.string.noise_plus_sample);
        add(fine,minus); add(fine,reset); add(fine,plus);
        content.addView(fine);

        TextView gainLabel=label(act,act.getString(R.string.noise_gain,0),14);
        content.addView(gainLabel);
        SeekBar gain=new SeekBar(act);
        gain.setMax(100);
        gain.setContentDescription(act.getString(R.string.noise_gain_desc));
        content.addView(gain,new LinearLayout.LayoutParams(-1,-2));
        gain.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar b,int progress,boolean fromUser) {
                if (fromUser && eng.state==NoiseAlignmentEngine.PLAYING) eng.gain(progress/100f);
                gainLabel.setText(act.getString(R.string.noise_gain,progress));
            }
            @Override public void onStartTrackingTouch(SeekBar b) {}
            @Override public void onStopTrackingTouch(SeekBar b) {}
        });

        TextView rms=label(act,act.getString(R.string.noise_meter_wait),13);
        content.addView(rms);
        record.setOnClickListener(v -> {
            if (!foreground || awaitingPermission) return;
            gain.setProgress(0);
            if (allowed(act)) { eng.record(selectedSeconds[0]); return; }
            pendingSeconds=selectedSeconds[0];
            awaitingPermission=true;
            eng.error=0;
            act.requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_NOISE_MIC);
        });
        play.setOnClickListener(v -> {
            if (!allowed(act)) { eng.error=R.string.noise_mic_permission; return; }
            gain.setProgress(0); eng.play();
        });
        stop.setOnClickListener(v -> { eng.stop(); gain.setProgress(0); });
        minusMs.setOnClickListener(v -> eng.nudge(-NoiseAlignmentEngine.RATE/1000.0));
        plusMs.setOnClickListener(v -> eng.nudge(NoiseAlignmentEngine.RATE/1000.0));
        minus.setOnClickListener(v -> eng.nudge(-1));
        plus.setOnClickListener(v -> eng.nudge(1));
        reset.setOnClickListener(v -> eng.resetPhase());

        AlertDialog dialog=new AlertDialog.Builder(act).setTitle(R.string.noise_experiment_title)
                .setView(scroll).setNegativeButton(R.string.noise_close,null).create();
        Runnable tick=new Runnable() {
            @Override public void run() {
                if (!dialog.isShowing()) return;
                int st=eng.state;
                NoiseProfile p=eng.profile;
                boolean has=p!=null, playing=st==NoiseAlignmentEngine.PLAYING, idle=st==NoiseAlignmentEngine.IDLE;
                record.setEnabled(idle && !awaitingPermission);
                duration.setEnabled(idle && !awaitingPermission);
                play.setEnabled(idle && has && !awaitingPermission);
                stop.setEnabled(st==NoiseAlignmentEngine.RECORDING || st==NoiseAlignmentEngine.ANALYZING || playing);
                for (View v:new View[]{minusMs,plusMs,minus,plus,reset}) v.setEnabled(has&&(idle||playing));
                gain.setEnabled(playing);
                if (!playing && gain.getProgress()!=0) gain.setProgress(0);
                if (eng.error!=0) status.setText(eng.error);
                else if (awaitingPermission) status.setText(R.string.noise_mic_wait);
                else if (st==NoiseAlignmentEngine.RECORDING) status.setText(act.getString(R.string.noise_recording,
                        eng.capturedFrames / NoiseAlignmentEngine.RATE, eng.captureSeconds));
                else if (st==NoiseAlignmentEngine.ANALYZING) status.setText(R.string.noise_analyzing);
                else if (st==NoiseAlignmentEngine.STOPPING) status.setText(R.string.noise_stopping);
                else if (has) status.setText(act.getString(R.string.noise_profile_status,p.frequency(),p.correlation*100));
                else status.setText(R.string.noise_idle);
                phase.setText(has ? act.getString(R.string.noise_phase,eng.offset*1000/p.rate,eng.offset*360/p.period)
                        : act.getString(R.string.noise_phase_empty));
                double measured=eng.liveRms;
                if (has && playing && measured>=0) {
                    double db=20*Math.log10(Math.max(1e-7,measured)/Math.max(1e-7,p.rms));
                    rms.setText(act.getString(R.string.noise_meter,db));
                } else rms.setText(R.string.noise_meter_wait);
                scope.invalidate();
                main.postDelayed(this,100);
            }
        };
        dialog.setOnDismissListener(d -> {
            main.removeCallbacks(tick); eng.stop();
            if (durationPicker[0]!=null) durationPicker[0].dismiss();
            if (active==eng) {
                active=null; activeDialog=null; owner=null;
                foreground=false; awaitingPermission=false; startWhenResumed=false;
            }
        });
        activeDialog=dialog;
        dialog.show();
        main.post(tick);
    }

    private static boolean allowed(Activity a) {
        return a.checkSelfPermission(Manifest.permission.RECORD_AUDIO)==PackageManager.PERMISSION_GRANTED;
    }

    private static TextView label(Context c,String value,float size) {
        TextView v=new TextView(c); v.setText(value); v.setTextSize(size);
        v.setPadding(0,ProTheme.dpi(c,4),0,ProTheme.dpi(c,4)); return v;
    }

    private static Button button(Context c,int text) {
        Button v=new Button(c); v.setText(text); v.setAllCaps(false); v.setTextSize(13); return v;
    }

    private static LinearLayout row(Context c) {
        LinearLayout l=new LinearLayout(c); l.setOrientation(LinearLayout.HORIZONTAL); return l;
    }

    private static void add(LinearLayout row,View b) {
        row.addView(b,new LinearLayout.LayoutParams(0,-2,1));
    }

    /** Two normalized phase traces, not a claim of acoustic alignment at the listener. */
    private static final class Scope extends View {
        private final NoiseAlignmentEngine eng;
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path=new Path();
        private final int accent;
        Scope(Context c,NoiseAlignmentEngine e,int a) { super(c); eng=e; accent=a; }
        @Override protected void onDraw(Canvas c) {
            float w=getWidth(), h=getHeight(), middle=h*.5f;
            c.drawColor(0xff101216);
            paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(1);
            paint.setColor(0xff333942);
            for (int i=1;i<8;i++) c.drawLine(w*i/8,0,w*i/8,h,paint);
            c.drawLine(0,middle,w,middle,paint);
            NoiseProfile p=eng.profile;
            if (p==null || w<=0) return;
            draw(c,p,0,1,0xffe0e6ea,w,h);
            draw(c,p,eng.offset,-1,accent,w,h);
        }
        private void draw(Canvas c,NoiseProfile p,double delay,int sign,int color,float w,float h) {
            path.reset();
            for (int i=0;i<=512;i++) {
                float x=w*i/512;
                float y=h*.5f-sign*p.at(2*p.period*i/512.0-delay)*h*.40f;
                if (i==0) path.moveTo(x,y); else path.lineTo(x,y);
            }
            paint.setColor(color); paint.setStrokeWidth(ProTheme.dp(getContext(),1.8f));
            c.drawPath(path,paint);
        }
    }
}
