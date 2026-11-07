package pl.bkubiak.bkrynek.client.gui.cloud;

public final class CloudMotion {
    private float value,target,start,elapsed;
    private final float duration;
    public CloudMotion(float initial,float seconds){value=target=start=initial;duration=Math.max(.0001f,seconds);elapsed=duration;}
    public void target(float next){if(target!=next){start=value;elapsed=0;target=next;}}
    public float value(){return value;}
    public float update(float delta){
        elapsed+=Math.max(0,delta);float progress=Math.min(1,elapsed/duration);
        float lo=0,hi=1,t=progress;
        for(int i=0;i<14;i++){t=(lo+hi)/2;float u=1-t;float x=3*u*u*t*.2f+3*u*t*t*.2f+t*t*t;if(x<progress)lo=t;else hi=t;}
        float u=1-t,ease=3*u*u*t*.8f+3*u*t*t+t*t*t;
        return value=progress>=1?target:start+(target-start)*ease;
    }
}
