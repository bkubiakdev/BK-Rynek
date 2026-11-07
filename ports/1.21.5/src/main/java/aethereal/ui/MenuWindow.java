package aethereal.ui;

import aethereal.model.*;
import aethereal.render.*;
import aethereal.ui.setting.TextFieldSettingElement;
import aethereal.ui.setting.SliderSettingElement;
import aethereal.type.*;
import net.minecraft.client.MinecraftClient;
import pl.bkubiak.bkrynek.client.gui.*;
import pl.bkubiak.bkrynek.client.gui.modern.MarketSounds;
import pl.bkubiak.bkrynek.client.market.*;
import pl.bkubiak.bkrynek.core.config.*;
import pl.bkubiak.bkrynek.market.*;
import java.util.*;
import java.lang.reflect.Field;

public final class MenuWindow extends AbstractWindow {
    public static final float MENU_WIDTH=1132,MENU_HEIGHT=750,COLLAPSED_HEADER_HEIGHT=70.5f;
    public static final float SIDEBAR_WIDTH=224;
    private final MarketFacade market;
    private final pl.bkubiak.bkrynek.client.gui.cloud.CloudMotion navSlide=new pl.bkubiak.bkrynek.client.gui.cloud.CloudMotion(0,.24f);
    private final Runnable closeScreen;
    private final Map<String,LabeledIconButton> buttons=new HashMap<>();
    private final Map<String,ConfigCard> cards=new HashMap<>();
    private final List<Widget> visibleWidgets=new ArrayList<>();
    private final List<Row> rows=new ArrayList<>();
    private final Map<String,SliderSettingElement> sliders=new HashMap<>();
    private final Set<String> invalid=new HashSet<>();
    private final ToggleAnimator opening=new ToggleAnimator(220,aethereal.math.Easings.EASE_IN_OUT_CUBIC);
    private final ToggleAnimator transition=new ToggleAnimator(150,aethereal.math.Easings.EASE_IN_OUT_CUBIC);
    private final TextFieldSettingElement search=field("", "Szukaj przedmiotu...", "",false);
    private TextFieldSettingElement dialogField;
    private String lastOperation="Gotowy",dialog="",status="Gotowy",selectedProfile="",group="Podstawowe";
    private Runnable confirmed;
    private Row capture;
    private MarketColorPicker colorPicker;
    private Row colorRow;
    private ServerEntry draft;
    private PriceEntry item;
    private int itemIndex=-1,tab;
    private pl.bkubiak.bkrynek.core.config.HudOptions hudDraft;
    private float scroll,listScroll,maxScroll,maxListScroll;
    private record ScrollTrack(float x,float y,float height,float max,boolean list){
        float thumb(){return Math.max(24,height*height/(height+max));}
    }
    private final List<ScrollTrack> scrollTracks=new ArrayList<>();
    private ScrollTrack draggedTrack;
    private float thumbGrab;
    private static String preview(String value){return MarketDisplayNames.plain(value);}
    private void moveThumb(float mouseY){
        var t=draggedTrack;float value=Math.max(0,Math.min(t.max,(mouseY-t.y-thumbGrab)/(t.height-t.thumb())*t.max));
        if(t.list)listScroll=value;else scroll=value;
    }
    private boolean dragging,closing,dirty;
    private long saveAt;
    public void closeAnimated(){flushChanges();closing=true;opening.state(false);}
    public boolean closingFinished(){return closing&&opening.isZero();}
    private float dragX,dragY;
    private final List<ItemIcon> itemIcons=new ArrayList<>();
    private record Row(String key,String label,Field field,Object target,TextFieldSettingElement input,ToggleSwitch toggle){}
    public record ItemIcon(PriceEntry entry,float x,float y){public String material(){return entry.material;}}
    public MenuWindow(MarketFacade market,Runnable closeScreen){
        super(MENU_WIDTH,MENU_HEIGHT);this.market=market;this.closeScreen=closeScreen;
        search.onChange(value->listScroll=0);opening.state(true);transition.force(true);reloadDraft();
    }
    public int tab(){return tab;}public List<ItemIcon> itemIcons(){return dialog.isEmpty()&&colorPicker==null?List.copyOf(itemIcons):List.of();}
    public boolean dismissDialog(){if(colorPicker!=null){colorPicker=null;return true;}if(capture!=null){capture=null;return true;}if(dialog.isEmpty())return false;dialog="";return true;}
    public void tab(int value){flushChanges();tab=value;scroll=listScroll=0;group="Podstawowe";search.inputField.clearText();transition.force(false);transition.state(true);buildRows();MarketSounds.tick();}
    public void editNew(PriceEntry entry){item=entry;itemIndex=-1;tab=0;buildRows();}
    public void refreshProfile(){reloadDraft();}
    private void reloadDraft(){hudDraft=ProfileCodec.GSON.fromJson(ProfileCodec.GSON.toJson(pl.bkubiak.bkrynek.client.BkRynekClient.serversConfig.hud),pl.bkubiak.bkrynek.core.config.HudOptions.class);if(hudDraft==null)hudDraft=new pl.bkubiak.bkrynek.core.config.HudOptions();dirty=false;var p=market.profile();draft=p==null?null:ProfileCodec.GSON.fromJson(ProfileCodec.GSON.toJson(p),ServerEntry.class);selectedProfile=p==null?"":p.profileName;itemIndex=draft!=null&&!draft.prices.isEmpty()?0:-1;item=itemIndex>=0?draft.prices.get(itemIndex):null;scroll=listScroll=0;buildRows();}
    private static TextFieldSettingElement field(String label,String placeholder,String initial,boolean masked){
        var f=new TextFieldSettingElement(Translation.clearText(label),null,Translation.clearText(placeholder),false,32768,masked,()->initial);f.fullWidth=true;return f;
    }
    private void buildRows(){
        for(var row:rows)if(row.input!=null)row.input.inputField.focused(false);
        rows.clear();invalid.clear();sliders.clear();if(draft==null)return;
        Object defaultTarget=tab==0?item:draft;if(defaultTarget==null||tab>1)return;
        for(String descriptor:tab==0?MarketFields.ITEM_FIELDS:MarketFields.SETTINGS_FIELDS){
            String[] parts=descriptor.split("\\|",2);if(!groupFor(parts[0]).equals(group))continue;
            if((parts[0].equals("minestarNextSlot")||parts[0].equals("minestarPrevSlot"))&&!Boolean.TRUE.equals(draft.minestarMode))continue;
            Object target=tab==1&&parts[0].startsWith("hud")?hudDraft:defaultTarget;
            try{Field f=target.getClass().getField(parts[0]);Object value=f.get(target);String key=parts[0];
                if(f.getType()==boolean.class||f.getType()==Boolean.class){
                    ToggleSwitch toggle=new ToggleSwitch(30,18,()->{try{return Boolean.TRUE.equals(f.get(target));}catch(Exception e){return false;}});
                    toggle.runnable(()->action(()->{boolean on=!Boolean.TRUE.equals(f.get(target));f.set(target,on);if(target==draft)modeChanged(key);changed(target);flushChanges();MarketSounds.tick();}));
                    rows.add(new Row(key,parts[1],f,target,null,toggle));
                }else{
                    String text=value==null?"":value instanceof String?value.toString():ProfileCodec.GSON.toJsonTree(value).toString();
                    if(key.equals("marketCommands"))text=String.join("; ",draft.marketCommands);
                    if(target instanceof PriceEntry&&key.equals("name"))text=preview(text);
                    if(target instanceof PriceEntry rule){if(key.equals("enchants"))text=pl.bkubiak.bkrynek.market.EnchantmentRules.format(rule.enchantments);if(key.equals("excludedEnchants"))text=rule.bannedEnchantsList==null?"":String.join("; ",rule.bannedEnchantsList);}
                    var input=field(parts[1],"",text,key.equals("loginPassword")||key.equals("webhookUrl"));input.parent(this);
                    input.onChange(v->{try{Object parsed=key.equals("marketCommands")?new ArrayList<>(Arrays.stream(v.split(";")).map(String::trim).filter(t->!t.isEmpty()).toList()):f.getType()==String.class?v:v.isBlank()?null:ProfileCodec.GSON.fromJson(v,f.getGenericType());if(target instanceof PriceEntry rule)pl.bkubiak.bkrynek.market.EnchantmentRules.apply(rule,key,parsed);f.set(target,parsed);invalid.remove(key);changed(target);}catch(Exception ex){invalid.add(key);}});
                    rows.add(new Row(key,parts[1],f,target,input,null));
                    float[] range=range(key);
                    if(range!=null){
                        var slider=new SliderSettingElement(Translation.clearText(parts[1]),null,SettingUnit.UNITS,range[1],range[0],range[2]);slider.parent(this);
                        slider.currentValueSupplier(()->{try{Object v=f.get(target);return v==null?range[0]:((Number)v).floatValue();}catch(Exception ex){return range[0];}});
                        slider.onValueChanged(v->{try{if(f.getType()==Integer.class||f.getType()==int.class)f.set(target,Math.round(v));else f.set(target,(double)Math.round(v*100)/100);invalid.remove(key);changed(target);}catch(Exception ex){invalid.add(key);}});
                        sliders.put(key,slider);
                    }

                }
            }catch(ReflectiveOperationException e){throw new IllegalStateException(parts[0],e);}
        }
    }
    private float[] range(String key){return switch(key){
        case "marketNextDelayMs"->new float[]{10,1000,1};case "marketConfirmDelayMs"->new float[]{0,1000,1};
        case "marketRestartDelayMs"->new float[]{0,5000,10};case "confirmAttempts","restartMultiplier"->new float[]{1,5,1};
        case "reconnectDelayMs"->new float[]{0,30,1};case "sellInterval"->new float[]{.1f,5,.1f};case "sellTax"->new float[]{0,25,.1f};
        case "hudHistoryLimit"->new float[]{0,10,1};case "hudX","hudY"->new float[]{0,4096,1};
        case "requiredCount","sellCount"->new float[]{1,64,1};
        case "refreshSlot","confirmSlot","sortingSlot","marketNextPageSlot","minestarNextSlot","minestarPrevSlot"->new float[]{0,53,1};default->null;};}
    private void modeChanged(String key){
        if(!Set.of("aggressiveAnarchiaMode","rapyMode","minestarMode").contains(key))return;
        boolean enabled=switch(key){case "rapyMode"->draft.rapyMode;case "minestarMode"->draft.minestarMode;default->draft.aggressiveAnarchiaMode;};
        if(!enabled){if(key.equals("minestarMode")&&!draft.rapyMode)draft.ignoreMarketTitle=false;buildRows();return;}
        draft.aggressiveAnarchiaMode=key.equals("aggressiveAnarchiaMode");draft.rapyMode=key.equals("rapyMode");draft.minestarMode=key.equals("minestarMode");
        if(draft.aggressiveAnarchiaMode)draft.refreshSlot=0;if(draft.rapyMode){draft.confirmSlot=11;draft.refreshSlot=1;draft.ignoreMarketTitle=true;}
        if(draft.minestarMode){draft.ignoreMarketTitle=true;draft.loreRegex=ProfileCodec.defaults("ref").loreRegex.replace("Koszt|Cena|Price","Cena|Koszt|Price");}
        buildRows();
    }
    private String groupFor(String key){
        if(tab==0){if(Set.of("name","material","maxPrice","sellPrice","requiredCount","sellCount","buyEnabled","sellEnabled","unitMode").contains(key))return "Podstawowe";return "Filtry";}
        if(Set.of("openBind","quickAddBind","scanKey","marketNextDelayMs","marketConfirmDelayMs","confirmAttempts","marketRestartDelayMs","restartMultiplier","unitMode").contains(key))return "Podstawowe";
        if(key.startsWith("sell")||key.equals("autoSellEnabled")||key.equals("autoRepair"))return "Sprzedaż";
        if(Set.of("autoJump","autoReconnect","reconnectDelayMs","usePremiumAccount","loginCommand","loginPassword","domains","webhookUrl","webhookScreenshot").contains(key))return "Połączenie";
        if(key.startsWith("hud")||key.startsWith("highlight")||key.equals("showHistory")||key.equals("debugScreenInfo"))return "Wygląd";
        return "Rynek i sloty";
    }
    @FunctionalInterface private interface Work{void run()throws Exception;}
    private void action(Work work){try{work.run();if(!dirty&&!status.equals("Zapisano automatycznie"))status="Gotowe";}catch(Exception e){status=Objects.toString(e.getMessage(),"Błąd operacji");MarketSounds.play("off");}}
    private float button(DrawCtx d,String id,String label,String icon,float x,float y,Runnable action){
        var b=buttons.computeIfAbsent(id,key->new LabeledIconButton(Translation.clearText(label),()->action(()->{action.run();MarketSounds.tick();}),Fonts.INTER_MEDIUM.get(),6,10,8,12));
        b.clickBehavior.clickCallback(()->action(()->{action.run();MarketSounds.tick();}));
        b.navigation=id.startsWith("tab");b.iconOnly=id.startsWith("sound");b.segment=id.startsWith("group");b.selected=b.navigation&&id.equals("tab"+tab)||b.segment&&id.equals("group"+tab+group);b.primary=id.startsWith("run")||id.equals("saveitem")||id.equals("savesettings");b.systemIcon=icon;
        b.setPosition(x,y);b.layout(d.layoutContext());b.animation(RynekUiContext.get().timing);b.render(d);visibleWidgets.add(b);return b.width();
    }
    private void text(DrawCtx d,String text,int size,float x,float y,int color){d.text(Fonts.INTER_MEDIUM.get(),text,size,x,y,color);}
    private void title(DrawCtx d,String text,float x,float y){d.text(Fonts.INTER_SEMIBOLD.get(),text,17,x,y,d.colorStack().computeColor(0xfff2f2f2,255));}
    private void drawField(DrawCtx d,TextFieldSettingElement f,float x,float y,float width){f.setPosition(x,y);f.draw(d,width,1);f.layout(d.layoutContext());f.animation(RynekUiContext.get().timing);visibleWidgets.add(f);}
    public void render(DrawCtx d){
        if(dirty&&System.nanoTime()>=saveAt)flushChanges();
        if(!market.operation().equals(lastOperation)){lastOperation=market.operation();status=lastOperation;if(!market.busy())reloadDraft();}
        visibleWidgets.clear();itemIcons.clear();scrollTracks.clear();opening.animate(RynekUiContext.get().timing);transition.animate(RynekUiContext.get().timing);
        var ui=RynekUiContext.get();var c=d.colorStack();c.push();c.alpha(opening.smoothAnimation());
        float scale=d.layoutContext().scaleFactor();
        d.fillRoundedRect(x(),y(),width(),height(),18,c.computeColor(0xff050505));
        ui.clip(x(),y(),width(),70.5f);
        d.fillRoundedRect(x(),y(),width(),height(),18,c.computeColor(0xff0d0d0d));ui.unclip();
        ui.clip(x(),y()+70.5f,SIDEBAR_WIDTH,height()-70.5f);
        d.fillRoundedRect(x(),y(),width(),height(),18,c.computeColor(0xff090909));ui.unclip();
        pl.bkubiak.bkrynek.system.render.BrandLogo.draw(d,x()+17,y()+14,44,c.computeColor(0xffffffff));
        title(d,"Rynek",x()+71,y()+18);text(d,"3.0.2",11,x()+72,y()+42,c.computeColor(0xff888888));
        String[] tabs={"Przedmioty","Ustawienia","Historia","Configi"};String[] tabIcons={"items","buttons","time","folder_fill"};
        navSlide.target(tab);float nav=navSlide.update(ui.timing.weight());
        text(d,"AUTOMARKET",11,x()+30,y()+94,c.computeColor(0xff666666));
        d.fillRoundedRect(x()+16,y()+122+nav*52,192,44,9,c.computeColor(0xff202020));
        for(int i=0;i<4;i++){int target=i;button(d,"tab"+i,tabs[i],tabIcons[i],x()+16,y()+122+i*52,()->tab(target));}
        d.fillRect(x()+30,y()+350,164,1,c.computeColor(0xff252525));
        button(d,"sound"+MarketSounds.enabled(),MarketSounds.enabled()?"Dźwięk włączony":"Wyciszono","audio",x()+24,y()+height()-60,MarketSounds::toggle);
        d.fillRoundedRect(x()+712,y()+16,230,40,11,c.computeColor(0xff141414));
        d.circle(x()+729,y()+36,3,c.computeColor(market.running()?0xffeeeeee:0xff666666));
        text(d,fit(d,market.profile()==null?"Brak profilu":market.profile().profileName,185,12),12,x()+742,y()+22,c.computeColor(0xffeeeeee));
        text(d,market.running()?"Rynek działa":"Rynek zatrzymany",10,x()+742,y()+39,c.computeColor(0xff888888));
        button(d,"run"+market.running(),market.running()?"Stop":"Start",market.running()?"cross":"dottedPlay",x()+966,y()+18,()->{if(market.running())market.stop();else action(()->{flushChanges();if(dirty)throw new IllegalArgumentException("Popraw nieprawidłowe pola przed startem");market.start();});});
        button(d,"close","","cross",x()+1078,y()+18,closeScreen);
        ui.clip(cx()+12,y()+82,892,height()-126);c.push();c.alpha(transition.smoothAnimation());
        if(tab==0)items(d);else if(tab==1)settings(d);else if(tab==2)history(d);else configs(d);
        c.pop();ui.unclip();
        text(d,fit(d,market.busy()?market.operation():status.equals("Gotowy")?market.operation():status,840,11),11,cx()+24,y()+height()-25,c.computeColor(0xff888888));
        if(dialog.isEmpty()&&colorPicker==null)for(var e:buttons.entrySet()){
            var button=e.getValue();if(!button.iconOnly||!visibleWidgets.contains(button))continue;
            var m=d.logicalMousePosition();if(m.x()<button.x()||m.x()>button.x()+button.width()||m.y()<button.y()||m.y()>button.y()+button.height())continue;
            String label=button.label.effective();float tw=Fonts.INTER_MEDIUM.get().getWidth(label,12);
            d.fillRoundedRect(x()+78,button.y()+12,tw+24,30,8,c.computeColor(0xff262626));
            text(d,label,12,x()+90,button.y()+20,c.computeColor(0xffeeeeee));
        }
        if(!dialog.isEmpty())dialog(d);
        if(colorPicker!=null)colorDialog(d);c.pop();
    }
    private float cx(){return x()+SIDEBAR_WIDTH;}
    private float cy(){return y()+18;}
    public float itemClipX(){return cx()+18;} public float itemClipY(){return cy()+187;}
    public float itemClipBottom(){return cy()+654;}
    private void items(DrawCtx d){
        title(d,"Przedmioty",cx()+24,cy()+80);text(d,(draft==null?0:draft.prices.size())+" wpisów",11,cx()+24,cy()+104,d.colorStack().computeColor(0xff888888,255));
        drawField(d,search,cx()+24,cy()+135,252);
        button(d,"add","Dodaj","plus",cx()+174,cy()+79,()->{var p=new PriceEntry();p.material="minecraft:diamond";p.name="Diament";editNew(p);scroll=0;});
        var ui=RynekUiContext.get();ui.clip(cx()+18,cy()+187,268,467);float yy=cy()+187-listScroll;int shown=0;
        if(draft!=null)for(int i=0;i<draft.prices.size();i++){
            var entry=draft.prices.get(i);String name=preview(entry.name==null?entry.material:entry.name);
            if(!pl.bkubiak.bkrynek.client.market.clean.MarketSearch.matches(entry.name,entry.material,search.inputField.text()))continue;
            shown++;if(yy+64<cy()+187||yy>cy()+654){yy+=72;continue;}
            int index=i;float rowY=yy;var card=cards.computeIfAbsent("item"+i,k->new ConfigCard("","",()->{itemIndex=index;item=draft.prices.get(index);group="Podstawowe";scroll=0;buildRows();}));
            card.showFolder=false;card.name=name;card.description=entry.maxPrice+" $  /  "+(Boolean.TRUE.equals(entry.unitMode)?"szt.":"stos");card.selected=itemIndex==i;card.setPosition(cx()+20,rowY);card.setSize(264,64);card.layout(d.layoutContext());card.animation(ui.timing);card.render(d);
            itemIcons.add(new ItemIcon(entry,cx()+36,rowY+18));
            if(rowY>=cy()+185&&rowY+64<=cy()+656)visibleWidgets.add(card);
            yy+=72;
        }
        if(shown==0){text(d,draft==null||draft.prices.isEmpty()?"Ten profil nie ma przedmiotów.":"Brak wyników wyszukiwania.",12,cx()+28,cy()+215,d.colorStack().computeColor(0xffaaaaaa,255));}
        maxListScroll=Math.max(0,shown*72-467);ui.unclip();scrollbar(d,cx()+287,cy()+187,467,listScroll,maxListScroll,true);
        d.fillRect(cx()+304,cy()+60,1,602,d.colorStack().computeColor(0xff111111,255));
        if(item==null){title(d,"Wybierz przedmiot",cx()+344,cy()+113);text(d,"Edytuj ceny, ilości i warunki dopasowania oferty.",12,cx()+344,cy()+144,d.colorStack().computeColor(0xff999999,255));return;}
        title(d,itemIndex<0?"Nowy przedmiot":fit(d,preview(Objects.toString(item.name,"Przedmiot")),380,17),cx()+328,cy()+80);
        groups(d,new String[]{"Podstawowe","Filtry"},cx()+328,cy()+113);
        form(d,cx()+328,cy()+160,564,472);
        if(itemIndex<0)button(d,"saveitem","Dodaj przedmiot","plus",cx()+328,cy()+656,()->action(()->{saveDraft();reloadDraft();}));
        else text(d,"Zmiany zapisują się automatycznie",12,cx()+328,cy()+667,d.colorStack().computeColor(0xff888888));
        if(itemIndex>=0)button(d,"deleteitem","Usuń","trash",cx()+800,cy()+656,()->confirm("Usunąć przedmiot?",()->{draft.prices.remove(itemIndex);item=null;itemIndex=-1;market.update(copyDraft());reloadDraft();}));
    }
    private void groups(DrawCtx d,String[] groups,float x,float y){
        float xx=x;for(String name:groups)xx+=button(d,"group"+tab+name,name,"arrow",xx,y,()->{group=name;scroll=0;buildRows();})+8;
    }
    private void settings(DrawCtx d){title(d,"Ustawienia rynku",cx()+24,cy()+80);text(d,"Zmiany zapisują się automatycznie.",11,cx()+24,cy()+106,d.colorStack().computeColor(0xff888888,255));
        groups(d,new String[]{"Podstawowe","Rynek i sloty","Sprzedaż","Połączenie","Wygląd"},cx()+24,cy()+133);
        form(d,cx()+24,cy()+180,870,448);
    }
    private void form(DrawCtx d,float x,float y,float width,float height){
        var ui=RynekUiContext.get();ui.clip(x,y,width,height);float yy=y+10-scroll;float gap=14,cardWidth=(width-gap-6)/2,col=cardWidth-24;int n=0;
        for(Row row:rows){int interactiveStart=visibleWidgets.size();float xx=x+(n%2)*(cardWidth+gap)+12;if(n>0&&n%2==0)yy+=96;
            d.fillRoundedRect(xx-12,yy-8,cardWidth,88,11,d.colorStack().computeColor(0xff0b0b0b));
            if(Set.of("openBind","quickAddBind","scanKey").contains(row.key)){
                text(d,row.label,15,xx,yy,d.colorStack().computeColor(0xffcccccc,255));int key;try{key=(Integer)row.field.get(row.target);}catch(Exception ex){key=-1;}
                String label=capture==row?"Naciśnij klawisz...":key<0?"Nie ustawiono":net.minecraft.client.util.InputUtil.Type.KEYSYM.createFromCode(key).getLocalizedText().getString();
                button(d,"bind"+row.key+label,label,"buttons",xx,yy+29,()->capture=row);
            }else if(row.key.equals("highlightColor")||row.key.equals("highlightColorStack")){
                text(d,row.label,15,xx,yy,d.colorStack().computeColor(0xffdddddd));
                String value;try{value=(String)row.field.get(row.target);}catch(Exception ex){value="#FFFFFFFF";}
                int rgb=(int)Long.parseLong(value.substring(1),16)|0xff000000;
                d.fillRoundedRect(xx,yy+32,28,28,6,d.colorStack().computeColor(rgb));
                button(d,"color"+row.key,"Wybierz kolor","pencil",xx+40,yy+29,()->{colorRow=row;try{colorPicker=new MarketColorPicker((String)row.field.get(row.target));}catch(Exception ex){status="Niepoprawny kolor";}});
            }else if(row.key.equals("highlightMode")){
                text(d,row.label,15,xx,yy,d.colorStack().computeColor(0xffcccccc,255));button(d,"highlight"+draft.highlightMode,"None".equals(draft.highlightMode)?"Wyłączone":"Stary BK-Rynek","display",xx,yy+29,()->{draft.highlightMode="None".equals(draft.highlightMode)?"Border":"None";changed(draft);flushChanges();});
            }else if(sliders.containsKey(row.key)){var slider=sliders.get(row.key);slider.setPosition(xx,yy);slider.animation(ui.timing);slider.draw(d,col,1);slider.layout(d.layoutContext());visibleWidgets.add(slider);}
            else if(row.input!=null)drawField(d,row.input,xx,yy,col-4);else{
                text(d,fit(d,row.label,col-45,15),15,xx,yy+17,d.colorStack().computeColor(0xffdddddd,255));row.toggle.setPosition(xx+col-34,yy+17);row.toggle.layout(d.layoutContext());row.toggle.setClickableArea(xx,yy,col,56);row.toggle.animation(ui.timing);row.toggle.render(d);visibleWidgets.add(row.toggle);
            }
            if(yy<y||yy+(row.toggle!=null?44:74)>y+height){visibleWidgets.subList(interactiveStart,visibleWidgets.size()).clear();if(row.input!=null)row.input.inputField.focused(false);}
            if(invalid.contains(row.key))text(d,"Niepoprawna wartość",10,xx,yy+70,d.colorStack().computeColor(0xffeeeeee,255));n++;
        }
        maxScroll=Math.max(0,((rows.size()+1)/2)*96+10-height);ui.unclip();scrollbar(d,x+width-3,y,height,scroll,maxScroll,false);
    }
    private ServerEntry copyDraft(){return ProfileCodec.GSON.fromJson(ProfileCodec.GSON.toJson(draft),ServerEntry.class);}
    private void changed(Object target){
        if(target==item&&itemIndex<0)return;
        dirty=true;saveAt=System.nanoTime()+400_000_000L;status="Zapisywanie...";
    }
    public void flushChanges(){
        if(!dirty||draft==null)return;
        saveAt=Long.MAX_VALUE;
        if(!invalid.isEmpty()){status="Nie zapisano: popraw nieprawidłowe pola";return;}
        try{hudDraft.validate();market.update(copyDraft());pl.bkubiak.bkrynek.client.BkRynekClient.serversConfig.hud=ProfileCodec.GSON.fromJson(ProfileCodec.GSON.toJson(hudDraft),pl.bkubiak.bkrynek.core.config.HudOptions.class);market.save();dirty=false;status="Zapisano automatycznie";}
        catch(Exception error){status="Nie zapisano: "+Objects.toString(error.getMessage(),"błąd zapisu");}
    }
    private void saveDraft(){
        if(!invalid.isEmpty())throw new IllegalArgumentException("Popraw pola: "+String.join(", ",invalid));if(draft==null)return;
        if(item!=null&&itemIndex<0){draft.prices.add(item);try{market.update(copyDraft());}catch(RuntimeException e){draft.prices.remove(item);throw e;}itemIndex=draft.prices.size()-1;}else market.update(copyDraft());
        dirty=false;status="Zapisano";
    }
    private void history(DrawCtx d){title(d,"Historia rynku",cx()+24,cy()+82);text(d,market.statistics(),13,cx()+24,cy()+116,d.colorStack().computeColor(0xffbbbbbb,255));
        text(d,market.finances(),13,cx()+24,cy()+142,d.colorStack().computeColor(0xffdddddd));
        d.fillRoundedRect(cx()+24,cy()+172,872,34,6,d.colorStack().computeColor(0xff0b0b0b,255));text(d,"PRZEDMIOT",10,cx()+38,cy()+184,d.colorStack().computeColor(0xff888888,255));text(d,"ILOŚĆ",10,cx()+650,cy()+184,d.colorStack().computeColor(0xff888888,255));text(d,"CENA",10,cx()+776,cy()+184,d.colorStack().computeColor(0xff888888,255));
        var ui=RynekUiContext.get();ui.clip(cx()+24,cy()+216,872,408);float yy=cy()+216-scroll;
        for(var entry:market.history()){text(d,fit(d,preview(entry.name),480,13),13,cx()+38,yy,d.colorStack().computeColor(0xffdddddd,255));text(d,""+entry.count,13,cx()+658,yy,d.colorStack().computeColor(0xffbbbbbb,255));text(d,""+entry.price,13,cx()+776,yy,d.colorStack().computeColor(0xffbbbbbb,255));yy+=38;}
        if(market.history().isEmpty()){title(d,"Jeszcze bez transakcji",cx()+320,cy()+274);text(d,"Potwierdzone zakupy pojawią się tutaj.",12,cx()+320,cy()+305,d.colorStack().computeColor(0xff888888,255));}
        maxScroll=Math.max(0,market.history().size()*38-430);ui.unclip();button(d,"reset","Reset sesji","arrow_rotation",cx()+24,cy()+656,()->confirm("Wyzerować statystyki sesji?",market::resetHistory));
    }
    private void configs(DrawCtx d){
        title(d,"Configi",cx()+24,cy()+80);text(d,"Profile AutoMarket - lokalnie i w chmurze",11,cx()+24,cy()+106,d.colorStack().computeColor(0xff888888,255));
        button(d,"create","Nowy profil","plus",cx()+24,cy()+133,()->prompt("Nowy profil","Nazwa profilu",v->{market.create(v);reloadDraft();}));
        button(d,"importjson","Import JSON","copy",cx()+160,cy()+133,()->action(()->{market.importProfile(MinecraftClient.getInstance().keyboard.getClipboard());reloadDraft();}));
        button(d,"importcode","Wczytaj kod","cloud",cx()+299,cy()+133,()->prompt("Import z chmury","BK-...",market::importCode));
        var ui=RynekUiContext.get();ui.clip(cx()+24,cy()+181,564,477);float yy=cy()+181-listScroll;
        for(var profile:market.profiles()){
            if(yy+64<cy()+181||yy>cy()+658){yy+=76;continue;}
            var card=cards.computeIfAbsent("profile"+profile.profileName,k->new ConfigCard(profile.profileName,"",()->selectedProfile=profile.profileName));
            card.description=profile.prices.size()+" przedmiotów"+(market.profile()!=null&&profile.profileName.equals(market.profile().profileName)?"  -  aktywny":"  -  lokalny");card.selected=profile.profileName.equals(selectedProfile);card.setPosition(cx()+24,yy);card.setSize(554,64);card.layout(d.layoutContext());card.animation(ui.timing);card.render(d);if(yy>=cy()+180&&yy+64<=cy()+659)visibleWidgets.add(card);yy+=76;
        }
        try{for(var share:market.shares()){
            if(yy+64<cy()+181||yy>cy()+658){yy+=76;continue;}
            var card=cards.computeIfAbsent("share"+share.key(),k->new ConfigCard(share.name(),share.code(),()->shareDialog(share)));card.setPosition(cx()+24,yy);card.setSize(554,64);card.layout(d.layoutContext());card.animation(ui.timing);card.render(d);if(yy>=cy()+180&&yy+64<=cy()+659)visibleWidgets.add(card);yy+=76;
        }}catch(Exception e){status=e.getMessage();}
        maxListScroll=Math.max(0,yy-(cy()+181-listScroll)-477);ui.unclip();scrollbar(d,cx()+584,cy()+181,477,listScroll,maxListScroll,true);
        d.fillRect(cx()+607,cy()+60,1,602,d.colorStack().computeColor(0xff111111,255));title(d,"Szczegóły profilu",cx()+632,cy()+82);
        text(d,fit(d,selectedProfile,240,14),14,cx()+632,cy()+121,d.colorStack().computeColor(0xffdddddd,255));text(d,"AutoMarket BKClient",11,cx()+632,cy()+145,d.colorStack().computeColor(0xff777777,255));
        button(d,"loadprofile","Wczytaj profil","display",cx()+632,cy()+182,()->{market.select(selectedProfile);reloadDraft();});
        button(d,"saveprofile","Zapisz aktywny","save",cx()+632,cy()+222,()->action(this::saveDraft));
        button(d,"rename","Zmień nazwę","pencil",cx()+632,cy()+262,()->prompt("Zmień nazwę","Nowa nazwa",v->{market.select(selectedProfile);market.rename(v);reloadDraft();}));
        button(d,"export","Kopiuj JSON","copy",cx()+632,cy()+302,()->{market.select(selectedProfile);MinecraftClient.getInstance().keyboard.setClipboard(market.exportProfile());reloadDraft();});
        button(d,"share","Udostępnij i kopiuj kod","cloud",cx()+632,cy()+342,()->{market.select(selectedProfile);market.share();reloadDraft();});
        button(d,"deleteprofile","Usuń profil","trash",cx()+632,cy()+382,()->confirm("Usunąć profil „"+selectedProfile+"”?",()->action(()->{market.delete(selectedProfile);reloadDraft();})));
        text(d,"Hasła i webhooki pozostają lokalnie.",10,cx()+632,cy()+454,d.colorStack().computeColor(0xff777777,255));
    }
    private void shareDialog(CloudLibrary.Entry share){dialog="Kod: "+share.code();dialogField=null;confirmed=()->{};shared=share;}
    private CloudLibrary.Entry shared;
    private void confirm(String title,Runnable yes){dialog=title;confirmed=yes;dialogField=null;shared=null;}
    @FunctionalInterface private interface TextWork{void run(String value)throws Exception;}
    private void prompt(String title,String placeholder,TextWork accept){dialog=title;shared=null;dialogField=field("",placeholder,"",false);confirmed=()->action(()->accept.run(dialogField.inputField.text().trim()));}
    private void dialog(DrawCtx d){
        visibleWidgets.clear();d.fillRoundedRect(x(),y(),width(),height(),12,d.colorStack().computeColor(0xb0000000,176));float xx=x()+(width()-420)/2,yy=y()+(height()-204)/2;
        d.fillOutlinedRoundedRect(xx,yy,420,204,12,1,d.colorStack().computeColor(0xff202020,255),d.colorStack().computeColor(0xff090909,255));title(d,fit(d,dialog,372,17),xx+24,yy+24);
        if(shared!=null){var s=shared;
            button(d,"copycode"+s.key(),"Kopiuj kod","copy",xx+24,yy+68,()->MinecraftClient.getInstance().keyboard.setClipboard(s.code()));
            button(d,"copyowner"+s.key(),"Kopiuj klucz właściciela","copy",xx+24,yy+108,()->MinecraftClient.getInstance().keyboard.setClipboard(s.ownerKey()));
            button(d,"deletecloud"+s.key(),"Usuń z chmury","trash",xx+24,yy+150,()->confirm("Usunąć własny config z chmury?",()->market.deleteShare(s)));
        }else{
            if(dialogField!=null)drawField(d,dialogField,xx+24,yy+60,372);
            button(d,"confirm"+dialog,"Potwierdź","checkmark",xx+24,yy+150,()->{var run=confirmed;dialog="";run.run();});
        }
        button(d,"cancel","Zamknij","cross",xx+300,yy+150,()->dialog="");
    }
    private void colorDialog(DrawCtx d){
        visibleWidgets.clear();float xx=x()+(width()-420)/2,yy=y()+(height()-440)/2;
        d.fillRoundedRect(x(),y(),width(),height(),12,d.colorStack().computeColor(0xb0000000,176));
        d.fillRoundedRect(xx,yy,420,440,12,d.colorStack().computeColor(0xff090909));
        title(d,colorRow.label,xx+24,yy+24);colorPicker.draw(d,xx+24,yy+60);
        button(d,"applycolor","Zastosuj","checkmark",xx+24,yy+390,()->action(()->{String value=colorPicker.value();colorRow.field.set(colorRow.target,value);invalid.remove(colorRow.key);colorPicker=null;changed(draft);flushChanges();}));
        button(d,"cancelcolor","Anuluj","cross",xx+296,yy+390,()->colorPicker=null);
    }
    private String fit(DrawCtx d,String value,float max,int size){while(value.length()>3&&d.textWidthPhysical(Fonts.INTER_MEDIUM.get(),value,size)>max)value=value.substring(0,Math.max(0,value.length()-4))+"...";return value;}
    private void scrollbar(DrawCtx d,float x,float y,float h,float offset,float max,boolean list){if(max<=0)return;scrollTracks.add(new ScrollTrack(x,y,h,max,list));float thumb=Math.max(24,h*h/(h+max));d.fillRoundedRect(x,y,h>0?2:0,h,1,d.colorStack().computeColor(0xff101010,255));d.fillRoundedRect(x,y+(h-thumb)*offset/max,2,thumb,1,d.colorStack().computeColor(0xff777777,255));}
    public boolean handleInput(InputEventContext e,boolean blocked){
        if(e.inputEvent() instanceof MouseButtonInput mouse&&mouse.action().press())flushChanges();
        if(colorPicker!=null){boolean used=colorPicker.handleInput(e);for(var widget:List.copyOf(visibleWidgets))used|=widget.handleInput(e,used);return true;}
        if(capture!=null&&e.inputEvent() instanceof KeyInput key&&key.keyAction().press()){var row=capture;capture=null;action(()->{row.field.set(row.target,key.keyCode()==256||key.keyCode()==259?-1:key.keyCode());changed(draft);flushChanges();});return true;}
        if(dialog.isEmpty()){
            float my=(float)e.logicalMousePosition().y();
            if(draggedTrack!=null){
                if(e.inputEvent() instanceof CursorMoveInput){moveThumb(my);return true;}
                if(e.inputEvent() instanceof MouseButtonInput m&&m.button()==0&&m.action().release()){moveThumb(my);draggedTrack=null;return true;}
            }
            if(e.inputEvent() instanceof MouseButtonInput m&&m.button()==0&&m.action().press()){
                for(var t:scrollTracks)if(e.inArea(t.x-7,t.y,16,t.height)){
                    float offset=t.list?listScroll:scroll,top=t.y+(t.height-t.thumb())*offset/t.max;
                    draggedTrack=t;thumbGrab=my>=top&&my<=top+t.thumb()?my-top:t.thumb()/2;
                    moveThumb(my);return true;
                }
            }
            if(e.inputEvent() instanceof ScrollInput wheel){
                boolean list=tab==0&&e.inArea(cx()+18,cy()+135,286,519)||tab==3&&e.inArea(cx()+18,cy()+181,580,477);
                boolean form=tab==0&&e.inArea(cx()+328,cy()+160,564,472)||tab==1&&e.inArea(cx()+24,cy()+180,870,448)||tab==2&&e.inArea(cx()+24,cy()+216,872,408);
                if(list){listScroll=Math.max(0,Math.min(maxListScroll,listScroll-(float)wheel.deltaY()*35));return true;}
                if(form){scroll=Math.max(0,Math.min(maxScroll,scroll-(float)wheel.deltaY()*35));return true;}
            }
        }
        boolean used=false;for(var widget:List.copyOf(visibleWidgets))used|=widget.handleInput(e,used);
        if(!dialog.isEmpty())return true;
        if(e.inputEvent() instanceof MouseButtonInput m&&m.button()==0){if(m.action().release())dragging=false;else if(!used&&e.inArea(x(),y(),width(),70.5f)){dragging=true;dragX=(float)e.logicalMousePosition().x()-x();dragY=(float)e.logicalMousePosition().y()-y();}}
        if(e.inputEvent() instanceof CursorMoveInput&&dragging){var l=RynekUiContext.get().layout;setPosition(Math.max(0,Math.min(l.logicalWidth()-width(),(float)e.logicalMousePosition().x()-dragX)),Math.max(0,Math.min(l.logicalHeight()-height(),(float)e.logicalMousePosition().y()-dragY)));}
        if(e.inputEvent() instanceof MouseButtonInput mouse&&mouse.action().release())flushChanges();
        if(e.inputEvent() instanceof KeyInput key&&key.keyCode()==257)flushChanges();
        return used;
    }
}
