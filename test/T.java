package ca.horizon.widget;
import java.io.*;
public class T { public static void main(String[] a) throws Exception {
  PrintWriter o=new PrintWriter(a[0]); long t0=1767225600000L; double la=51.51,lo=-0.13;
  for(int i=0;i<2000;i++){ long t=t0+i*(365L*86400000/2000)+i*7919L; 
    double[] s=Sky.at(0,t,la,lo),m=Sky.at(1,t,la,lo); o.println("S,"+t+","+s[0]+","+s[1]); o.println("M,"+t+","+m[0]+","+m[1]+","+Sky.moonLight(t,la,lo)[0]);
    if(i%5==0) for(int b=0;b<2;b++){ Sky.Pass p=Sky.pass(b,t,la,lo); o.println((b==0?"PS,":"PM,")+t+","+p.rise+","+p.set);} }
  o.close(); } }
