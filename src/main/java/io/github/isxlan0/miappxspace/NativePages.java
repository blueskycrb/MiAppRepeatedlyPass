package io.github.isxlan0.miappxspace;

import android.app.Activity;
import android.content.*;
import android.os.Bundle;
import java.lang.reflect.*;
import java.util.*;


/** Builds on SecurityCore's own activity, MIUI preference cells and dropdowns. */
final class NativePages {
    static final String DETAIL="com.miui.xspace.ui.activity.XSpaceDefaultAppActivity", USER="io.github.isxlan0.miappxspace.instance_user", STOCK="io.github.isxlan0.miappxspace.stock_enable";
    static void open(Context context,String pkg,int user){
        Intent intent=new Intent().setClassName("com.miui.securitycore",DETAIL).putExtra("package_name",pkg);
        if(user>=0)intent.putExtra(USER,user);
        context.startActivity(intent);
    }
    static void install(ClassLoader loader){
        Hooks.hookMethod(JavaBindings.method("ui.detail.create"),new HookCallback(){
            @Override protected void afterHookedMethod(Param m)throws Throwable{if(!m.hasThrowable())setup(m.thisObject);}
        });
        Hooks.hookMethod(JavaBindings.method("ui.detail.resume"),new HookCallback(){
            @Override protected void afterHookedMethod(Param m)throws Throwable{if(HookReflect.getAdditionalInstanceField(m.thisObject,"miapp.page")!=null)refresh(m.thisObject);}
        });
        Hooks.hookMethod(JavaBindings.method("contract.detail.activity"),new HookCallback(){
            @Override protected void afterHookedMethod(Param m){
                Activity activity=(Activity)m.thisObject;int id=activity.getIntent().getIntExtra(USER,-1);
                if(id>=0){android.widget.TextView title=(android.widget.TextView)activity.findViewById(JavaBindings.resource("id/name"));if(title!=null)title.setText(CloneSlots.label(title.getText(),id));}
                if(activity.getIntent().hasExtra(STOCK))try{
                    if(!Integer.valueOf(0).equals(Reflect.call(activity,"getLaunchedFromUid")))throw new SecurityException("仅 root 命令可调用系统分身创建入口。");
                    activity.getIntent().removeExtra(STOCK);
                    String pkg=activity.getIntent().getStringExtra("package_name");
                    SecurityUi.async(activity,"正在创建系统分身…",()->StockClone.change(activity,pkg,true),activity::finish);
                }catch(Exception e){SecurityUi.message(activity,e);}
            }
        });
    }
    static Object pref(Context c,String type,String key,String title)throws Exception{
        Class<?> cls=HookReflect.findClass(type,c.getClassLoader());Object value;
        try{value=cls.getConstructor(Context.class).newInstance(c);}
        catch(NoSuchMethodException missing){value=cls.getConstructor(Context.class,android.util.AttributeSet.class).newInstance(c,null);}
        Reflect.call(value,"setKey",key);Reflect.call(value,"setTitle",title);Reflect.call(value,"setPersistent",false);return value;
    }
    interface Change{boolean run(Object value)throws Exception;}
    static void listener(Object pref,String setter,Change change)throws Exception{
        Method found=null;for(Method method:pref.getClass().getMethods())if(method.getName().equals(setter)){found=method;break;}
        if(found==null)throw new NoSuchMethodException(setter);
        Class<?> type=found.getParameterTypes()[0];
        Object proxy=Proxy.newProxyInstance(type.getClassLoader(),new Class<?>[]{type},(object,method,args)->{
            if(method.getName().equals("toString"))return "MiApp native preference listener";
            if(method.getName().equals("hashCode"))return System.identityHashCode(object);
            if(method.getName().equals("equals"))return object==args[0];
            try{return change.run(args.length>1?args[1]:args[0]);}catch(Exception e){SecurityUi.message((Context)Reflect.call(pref,"getContext"),e);return false;}
        });
        found.invoke(pref,proxy);
    }
    static void setup(Object fragment)throws Exception{
        Context c=(Context)Reflect.call(fragment,"getContext");Activity activity=(Activity)Reflect.call(fragment,"getActivity");
        String pkg=activity.getIntent().getStringExtra("package_name");if(pkg==null)return;
        Object screen=Reflect.call(fragment,"getPreferenceScreen");
        Object checkbox=Reflect.call(fragment,"findPreference","checkbox"),personal=Reflect.call(fragment,"findPreference","xspace_setting");
        int selected=activity.getIntent().getIntExtra(USER,-1);
        if(selected>=0){JavaBindings.call("pref.clear",screen);}
        else{
            Reflect.call(checkbox,"setTitle","系统分身");Reflect.call(checkbox,"setSummary","使用系统提供分身,用户ID999,应用位ID为2");
            Reflect.call(checkbox,"setOrder",0);Reflect.call(personal,"setOrder",20);
        }
        Object category=pref(c,"miuix.preference.PreferenceCategory","miapp.instances",selected<0?"应用分身":"分身管理");
        Reflect.call(category,"setOrder",10);JavaBindings.call("pref.add",screen,category);
        HookReflect.setAdditionalInstanceField(fragment,"miapp.page",category);
        if(selected<0){
            Object limit=pref(c,"miuix.preference.TextPreference","miapp.limit","全局分身上限（不含原版）");
            Reflect.call(limit,"setOrder",9);JavaBindings.call("pref.add",screen,limit);
            HookReflect.setAdditionalInstanceField(fragment,"miapp.limit",limit);
            listener(limit,"setOnPreferenceClickListener",value->{editLimit(fragment);return true;});
            Object defaults=pref(c,"miuix.preference.DropDownPreference","miapp.default","默认打开应用");
            JavaBindings.call("pref.add",personal,defaults);HookReflect.setAdditionalInstanceField(fragment,"miapp.default",defaults);
            // Preserve WeChat/QQ's native payment/login/share rows; unknown apps use a general default row.
            for(String field:new String[]{"d","e","f"}){
                Object row=JavaBindings.get("detail."+field,fragment);String key=(String)Reflect.call(row,"getKey");
                if(key.equals("send")||key.equals("login")||key.equals("open"))Reflect.call(row,"setVisible",false);
            }
            if(!pkg.equals("com.tencent.mm"))Reflect.call(JavaBindings.get("detail.g",fragment),"setVisible",false);
        }
        refresh(fragment);
    }
    static void editLimit(Object fragment)throws Exception{
        Context c=(Context)Reflect.call(fragment,"getContext");
        int current=ProfileRpc.call("config",null,-1).getInt("limit",CloneSlots.DEFAULT_LIMIT);
        android.widget.EditText input=new android.widget.EditText(c);
        input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);input.setSingleLine(true);
        input.setText(Integer.toString(current));input.selectAll();
        android.app.AlertDialog dialog=new android.app.AlertDialog.Builder(c)
            .setTitle("全局分身上限")
            .setMessage("每个应用可创建 1–"+CloneSlots.CAPACITY+" 个分身（含系统双开，不含原版）。默认 3；建议先少量增加。\n\n仅修改创建上限，不会自动创建或删除分身；已有数据和编号保留。大量分身会增加存储、内存和耗电，地址容量不代表设备可稳定运行的数量。")
            .setView(input).setNegativeButton("取消",null).setPositiveButton("保存",null).create();
        dialog.setOnShowListener(ignored->dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            final int limit;
            try{limit=CloneSlots.validateLimit(Integer.parseInt(input.getText().toString().trim()));}
            catch(IllegalArgumentException invalid){input.setError("请输入 1–"+CloneSlots.CAPACITY+" 的整数");return;}
            dialog.dismiss();
            SecurityUi.async(c,"正在保存分身上限…",()->ProfileRpc.call("set-limit",null,limit),()->{
                try{refresh(fragment);}catch(Exception error){SecurityUi.message(c,error);}
            });
        }));
        dialog.show();
    }
    static void dropdown(Object fragment,Object row,String resolverKey,int[] ids,CharSequence label)throws Exception{
        Context c=(Context)Reflect.call(fragment,"getContext");Activity activity=(Activity)Reflect.call(fragment,"getActivity");String pkg=activity.getIntent().getStringExtra("package_name");
        SharedPreferences prefs=c.getSharedPreferences("miapp_xspace_defaults",0);String savedKey=pkg+"|"+resolverKey;
        boolean custom="*".equals(resolverKey)&&ResolverDefaults.hasOverrides(prefs.getAll(),pkg);
        String[] entries=new String[ids.length+1+(custom?1:0)],values=new String[entries.length];entries[0]="每次询问";values[0]="-1";
        for(int i=0;i<ids.length;i++){entries[i+1]=CloneSlots.label(label,ids[i]);values[i+1]=Integer.toString(ids[i]);}
        if(custom){entries[entries.length-1]="按已记住的选择";values[values.length-1]=Integer.toString(ResolverDefaults.CUSTOM);}
        JavaBindings.call("dropdown.entries",row,(Object)entries);JavaBindings.call("dropdown.values",row,(Object)values);
        JavaBindings.set("dropdown.field",row,values);
        int saved=prefs.getInt(savedKey,-1);
        if(saved>=0&&!CloneSlots.contains(ids,saved)){prefs.edit().remove(savedKey).apply();saved=-1;}
        JavaBindings.call("dropdown.select",row,Integer.toString(custom?ResolverDefaults.CUSTOM:saved));Reflect.call(row,"setEnabled",ids.length>1);
        listener(row,"setOnPreferenceChangeListener",value->{
            int user=Integer.parseInt(value.toString());
            if(user==ResolverDefaults.CUSTOM)return false;
            SharedPreferences.Editor edit=prefs.edit();
            // Changing the package-wide choice also resets remembered per-activity choices.
            if("*".equals(resolverKey))for(String key:prefs.getAll().keySet())if(key.startsWith(pkg+"|"))edit.remove(key);
            edit.putInt(savedKey,user).apply();
            Class<?> settings=HookReflect.findClass("android.provider.MiuiSettings$XSpace",c.getClassLoader());
            HookReflect.callStaticMethod(settings,"setAskType",c,resolverKey,user==0?1:user==999?2:0);
            return true;
        });
    }
    static void refresh(Object fragment)throws Exception{
        Context c=(Context)Reflect.call(fragment,"getContext");Activity activity=(Activity)Reflect.call(fragment,"getActivity");
        if(activity==null||!SecurityUi.valid(c))return;
        String pkg=activity.getIntent().getStringExtra("package_name");int selected=activity.getIntent().getIntExtra(USER,-1);
        Bundle instances=ProfileRpc.call("instances",pkg,-1);int[] ids=instances.getIntArray("ids");
        int limit=instances.getInt("limit",CloneSlots.DEFAULT_LIMIT);
        CharSequence label=c.getPackageManager().getApplicationLabel(c.getPackageManager().getApplicationInfo(pkg,0));
        Object category=HookReflect.getAdditionalInstanceField(fragment,"miapp.page");JavaBindings.call("pref.clear",category);
        if(selected>=0){
            Object start=pref(c,"miuix.preference.TextPreference","miapp.start","启动 "+CloneSlots.label(label,selected));JavaBindings.call("pref.add",category,start);
            listener(start,"setOnPreferenceClickListener",value->{SecurityUi.start(c,pkg,selected);return true;});
            Object remove=pref(c,"miuix.preference.TextPreference","miapp.remove","删除这个分身");JavaBindings.call("pref.add",category,remove);
            listener(remove,"setOnPreferenceClickListener",value->{
                Reflect.call(remove,"setTitle","确认删除 "+CloneSlots.label(label,selected));Reflect.call(remove,"setSummary","删除会清除这个分身的全部应用数据，再次点击确认。");
                listener(remove,"setOnPreferenceClickListener",again->{SecurityUi.async(c,"正在删除分身…",()->{
                    Bundle result=ProfileRpc.call("remove",pkg,selected);if(result.getBoolean("stock"))StockClone.change(c,pkg,false);
                },activity::finish);return true;});return true;
            });return;
        }
        Object limitRow=HookReflect.getAdditionalInstanceField(fragment,"miapp.limit");
        if(limitRow!=null){
            JavaBindings.call("text.value",limitRow,Integer.toString(limit));
            Reflect.call(limitRow,"setSummary","对所有应用生效；调低不会删除已有分身。列表显示已创建分身和下一个可创建位置。");
        }
        int next=-1;try{next=CloneSlots.next(ids,limit);}catch(IllegalStateException ignored){}
        for(int id:CloneSlots.users(limit)){
            boolean exists=CloneSlots.contains(ids,id);
            if(!exists&&id!=next)continue;
            Object row=pref(c,"miuix.preference.TextPreference","miapp.user."+id,CloneSlots.label(label,id));
            android.graphics.drawable.Drawable icon=c.getPackageManager().getApplicationIcon(pkg);
            int size=c.getResources().getDimensionPixelSize(JavaBindings.resource("dimen/xspace_resolve_app_icon_size"));
            android.graphics.Bitmap bitmap=android.graphics.Bitmap.createBitmap(size,size,android.graphics.Bitmap.Config.ARGB_8888);
            icon.setBounds(0,0,size,size);icon.draw(new android.graphics.Canvas(bitmap));
            Reflect.call(row,"setIcon",new android.graphics.drawable.BitmapDrawable(c.getResources(),bitmap));
            JavaBindings.call("text.value",row,exists?"已创建":"点击创建");Reflect.call(row,"setEnabled",exists||id==next);
            JavaBindings.call("pref.add",category,row);
            listener(row,"setOnPreferenceClickListener",value->{
                if(exists)open(c,pkg,id);
                else SecurityUi.async(c,"正在创建 "+CloneSlots.label(label,id)+"…",()->{
                    Bundle result=ProfileRpc.call("add",pkg,-1);
                    if(result.getBoolean("stock"))StockClone.change(c,pkg,true);
                    else SecurityUi.prepareClone(result.getInt("user"));
                },()->{try{refresh(fragment);}catch(Exception e){SecurityUi.message(c,e);}});
                return true;
            });
        }
        // Lowering the limit must not hide existing data or change its identity.
        for(int id:ids)if(id!=0&&!CloneSlots.allowed(id,limit)){
            Object row=pref(c,"miuix.preference.TextPreference","miapp.legacy."+id,CloneSlots.label(label,id));
            Reflect.call(row,"setSummary","超出当前创建上限，数据保留，可正常管理");JavaBindings.call("pref.add",category,row);listener(row,"setOnPreferenceClickListener",value->{open(c,pkg,id);return true;});
        }
        Object personal=Reflect.call(fragment,"findPreference","xspace_setting");Reflect.call(personal,"setEnabled",ids.length>1);
        Object defaults=HookReflect.getAdditionalInstanceField(fragment,"miapp.default");dropdown(fragment,defaults,"*",ids,label);
        Class<?> settings=HookReflect.findClass("android.provider.MiuiSettings$XSpace",c.getClassLoader());
        for(String field:new String[]{"d","e","f"}){
            Object row=JavaBindings.get("detail."+field,fragment);String key=(String)Reflect.call(row,"getKey");
            String resolverKey=(String)HookReflect.callStaticMethod(settings,"getSettingAppType",key);
            if(!resolverKey.isEmpty())dropdown(fragment,row,resolverKey,ids,label);
        }
        Object checkbox=Reflect.call(fragment,"findPreference","checkbox");Reflect.call(checkbox,"setChecked",CloneSlots.contains(ids,999));
    }
}
