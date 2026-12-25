package dev.sirsips;
import java.util.*;
import java.io.*;

final class Voice {
    // Short-term spectral shape with a Hann window and mel-spaced filters.
    static final int N=320, B=36, D=12;
    static final double[] window=new double[N], coeff=new double[B];
    static {
        for(int i=0;i<N;i++) window[i]=.5-.5*Math.cos(2*Math.PI*i/(N-1));
        for(int i=0;i<B;i++) coeff[i]=2*Math.cos(2*Math.PI*(800*Math.pow(9,i/35.0)-700)/16000);
    }
    static float[] features(short[] frame){
        double[] band=new double[B];
        for(int j=0;j<B;j++){
            double p=0,q=0;
            for(int i=1;i<N;i++){
                double s=(frame[i]-.95*frame[i-1])*window[i]+coeff[j]*p-q;
                q=p; p=s;
            }
            band[j]=Math.log(10000+p*p+q*q-coeff[j]*p*q);
        }
        float[] out=new float[D];
        double norm=1;
        for(int k=0;k<D;k++){
            for(int j=0;j<B;j++) out[k]+=band[j]*Math.cos(Math.PI*(k+1)*(j+.5)/B);
            norm+=out[k]*out[k];
        }
        for(int k=0;k<D;k++) out[k]/=Math.sqrt(norm);
        return out;
    }
    // Align recordings at slightly different speaking speeds.
    static double distance(float[][] a,float[][] b){
        int n=a.length,m=b.length;
        if(Math.max(n,m)>1.55*Math.min(n,m)) return 2;
        double[] prev=new double[m+1];
        Arrays.fill(prev,1e6); prev[0]=0;
        for(int i=1;i<=n;i++){
            double[] row=new double[m+1]; Arrays.fill(row,1e6);
            for(int j=1;j<=m;j++){
                if(Math.abs((double)i/n-(double)j/m)>.20) continue;
                double diff=0;
                for(int k=0;k<D;k++){ double x=a[i-1][k]-b[j-1][k]; diff+=x*x; }
                row[j]=diff+Math.min(prev[j-1],.12+Math.min(prev[j],row[j-1]));
            }
            prev=row;
        }
        return prev[m]/Math.max(n,m);
    }
    static boolean matches(List<float[][]> samples,float[][] test){
        if(samples.size()!=3)return false;
        double baseline=0;
        double[] score=new double[3];
        for(int i=0;i<3;i++){
            baseline+=distance(samples.get(i),samples.get((i+1)%3))/3;
            score[i]=distance(samples.get(i),test);
        }
        Arrays.sort(score);
        return score[1]<Math.min(.84,Math.max(.38,baseline*1.25+.045));
    }
    double noise=65;
    int quiet=0, loud=0;
    boolean overflow=false;
    final ArrayList<float[]> frames=new ArrayList<>();
    float[][] accept(short[] pcm){
        double power=0;
        for(short x:pcm) power+=(double)x*x;
        double rms=Math.sqrt(power/N);
        boolean voiced=rms>Math.max(110,noise*3);
        if(frames.isEmpty()&&!voiced)noise=.94*noise+.06*rms;
        if(voiced||!frames.isEmpty()){
            if(frames.size()<170)frames.add(features(pcm));else overflow=true;
            if(voiced){quiet=0;loud++;} else quiet++;
            if(quiet>=19){
                int n=frames.size()-quiet;
                float[][] result=(!overflow&&loud>=10&&n>=15&&n<=150)?
                    frames.subList(0,n).toArray(new float[0][]):null;
                frames.clear(); quiet=loud=0; overflow=false;
                return result;
            }
        }
        return null;
    }
}
