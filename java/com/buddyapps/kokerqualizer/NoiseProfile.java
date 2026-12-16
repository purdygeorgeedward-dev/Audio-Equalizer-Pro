package com.buddyapps.kokerqualizer;

/** Experimental periodic-noise profiling, no Android dependencies. */
final class NoiseProfile {
    final int rate;
    final double period;
    final double correlation;
    final double rms;
    private final float[] wave;

    private NoiseProfile(int rate, double period, double correlation, double rms, float[] wave) {
        this.rate = rate; this.period = period; this.correlation = correlation; this.rms = rms; this.wave = wave;
    }

    double frequency() { return rate / period; }

    /** A normalized periodic template, interpolated at fractional sample offsets. */
    float at(double sample) {
        double x = sample * wave.length / period;
        x -= Math.floor(x / wave.length) * wave.length;
        if (x >= wave.length) x = 0;
        int i = (int)x;
        return (float)(wave[i] + (wave[(i + 1) % wave.length] - wave[i]) * (x - i));
    }

    double wrap(double samples) {
        return samples - Math.floor(samples / period + .5) * period;
    }

    /** Find a stable repeating component between 40 and 500 Hz; never loop arbitrary speech/noise. */
    static NoiseProfile analyze(short[] pcm, int rate) {
        if (pcm == null || rate < 8000 || pcm.length < rate) return null;
        double mean = 0, power = 0;
        for (short v : pcm) mean += v / 32768.0;
        mean /= pcm.length;
        for (short v : pcm) { double x = v / 32768.0 - mean; power += x*x; }
        double rms = Math.sqrt(power / pcm.length);
        if (rms < .0005) return null;

        // Low-pass/decimate just for the coarse period estimate.
        int stride = Math.max(1, rate / 4000);
        float[] reduced = new float[pcm.length / stride];
        for (int k=0; k<reduced.length; k++) {
            double a=0;
            for (int j=0; j<stride; j++) a += pcm[k*stride+j]/32768.0 - mean;
            reduced[k]=(float)(a/stride);
        }
        int low = Math.max(2, (int)Math.floor(rate / (500.0 * stride)));
        int high = (int)Math.ceil(rate / (40.0 * stride));
        double[] scores = new double[high+2];
        double best = -1;
        for (int i=low-1; i<=high+1; i++) {
            scores[i] = corr(reduced, i);
            if (i>=low && i<=high && scores[i]>best) best=scores[i];
        }
        if (best < .72) return null;
        int lag = -1;
        // Favor the earliest strong local maximum, not a multiple of the actual cycle.
        for (int i=low; i<=high; i++) {
            if (scores[i]>=scores[i-1] && scores[i]>=scores[i+1] && scores[i]>=best-.06 && scores[i]>=.72) {
                lag=i; break;
            }
        }
        if (lag<0) return null;

        int center=lag*stride, min=Math.max(rate/500, center-stride*2), max=Math.min(rate/40, center+stride*2);
        int peak=min; double peakScore=-1;
        for (int k=min; k<=max; k++) {
            double v=corrFull(pcm,k,mean);
            if (v>peakScore) { peakScore=v; peak=k; }
        }
        if (peakScore < .66) return null;
        double a=corrFull(pcm,Math.max(1,peak-1),mean), b=peakScore, c=corrFull(pcm,peak+1,mean);
        double den=a-2*b+c;
        double correction=Math.abs(den)<1e-10 ? 0 : Math.max(-.5,Math.min(.5,.5*(a-c)/den));
        double period=peak+correction;
        if (period<rate/505.0 || period>rate/39.5) return null;

        // Average many cycles at fractional positions. Rebuild only low harmonics, retaining phase.
        int bins=512, cycles=(int)((pcm.length-2)/period);
        double[] raw=new double[bins];
        for (int i=0; i<bins; i++) {
            double sum=0;
            for (int k=0; k<cycles; k++) {
                double at=(k+i/(double)bins)*period;
                int n=(int)at;
                sum+=(pcm[n]+(pcm[n+1]-pcm[n])*(at-n))/32768.0-mean;
            }
            raw[i]=sum/cycles;
        }
        int harmonics=Math.max(1,Math.min(12,(int)(650*period/rate)));
        float[] wave=new float[bins];
        for (int h=1; h<=harmonics; h++) {
            double re=0, im=0;
            for (int i=0; i<bins; i++) {
                double angle=2*Math.PI*h*i/bins;
                re+=raw[i]*Math.cos(angle); im+=raw[i]*Math.sin(angle);
            }
            for (int i=0; i<bins; i++) {
                double angle=2*Math.PI*h*i/bins;
                wave[i]+=(float)(2.0/bins*(re*Math.cos(angle)+im*Math.sin(angle)));
            }
        }
        double crest=0, templatePower=0;
        for (float v:wave) { crest=Math.max(crest,Math.abs(v)); templatePower+=v*v; }
        if (crest<.0005 || Math.sqrt(templatePower/bins)<rms*.3) return null;
        for (int i=0; i<bins; i++) wave[i]/=(float)crest;
        return new NoiseProfile(rate,period,peakScore,rms,wave);
    }

    private static double corr(float[] x, int lag) {
        double xy=0,xx=0,yy=0;
        for (int i=0; i<x.length-lag; i++) {
            double a=x[i], b=x[i+lag]; xy+=a*b; xx+=a*a; yy+=b*b;
        }
        return xx>0 && yy>0 ? xy/Math.sqrt(xx*yy) : 0;
    }

    private static double corrFull(short[] x,int lag,double mean) {
        double xy=0,xx=0,yy=0;
        for (int i=0; i<x.length-lag; i+=4) {
            double a=x[i]/32768.0-mean, b=x[i+lag]/32768.0-mean;
            xy+=a*b; xx+=a*a; yy+=b*b;
        }
        return xx>0 && yy>0 ? xy/Math.sqrt(xx*yy) : 0;
    }
}
