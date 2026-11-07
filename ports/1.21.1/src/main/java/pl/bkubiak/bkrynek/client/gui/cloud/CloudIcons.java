package pl.bkubiak.bkrynek.client.gui.cloud;

import aethereal.render.DrawCtx;

public final class CloudIcons {
    private CloudIcons(){}
    public static void draw(DrawCtx d,String icon,float x,float y,float size,int color){
        float u=size/20;
        switch(icon){
            case "items" -> {
                outline(d,x+2*u,y+4*u,16*u,13*u,2*u,1.5f*u,color);
                d.fillRoundedRect(x+2*u,y+9*u,16*u,1.5f*u,.7f*u,color);
                d.fillRoundedRect(x+8*u,y+11*u,4*u,2.5f*u,u,color);
            }
            case "buttons" -> {
                d.fillRoundedRect(x+2*u,y+5*u,16*u,1.5f*u,.75f*u,color);
                d.fillRoundedRect(x+2*u,y+14*u,16*u,1.5f*u,.75f*u,color);
                ring(d,x+7*u,y+5.75f*u,2.4f*u,1.4f*u,color);
                ring(d,x+14*u,y+14.75f*u,2.4f*u,1.4f*u,color);
            }
            case "cloud","folder_fill" -> {
                d.circle(x+6.5f*u,y+10.5f*u,4.1f*u,color);
                d.circle(x+10.8f*u,y+8.2f*u,5.2f*u,color);
                d.circle(x+15.2f*u,y+11*u,3.4f*u,color);
                d.fillRoundedRect(x+5*u,y+10.2f*u,11.5f*u,4.5f*u,2.25f*u,color);
            }
            default -> pl.bkubiak.bkrynek.system.render.UiIcons.draw(d,icon,x,y,size,color);
        }
    }
    private static void outline(DrawCtx d,float x,float y,float w,float h,float r,float edge,int c){d.fillOutlinedRoundedRect(x,y,w,h,r,edge,c,0);}
    private static void ring(DrawCtx d,float x,float y,float r,float edge,int c){outline(d,x-r,y-r,r*2,r*2,r,edge,c);}
}
