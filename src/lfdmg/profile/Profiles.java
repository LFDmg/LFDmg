package lfdmg.profile;

import com.google.gson.*;
import java.util.*;

public final class Profiles {
    public record Profile(String id,String name,boolean selected,boolean inventoryVisible,String power,String pet){}
    private static String field(JsonObject o,String key){
        return o.has(key)&&o.get(key).isJsonPrimitive()?o.get(key).getAsString():"";
    }
    private static JsonObject obj(JsonObject o,String key){
        return o.has(key)&&o.get(key).isJsonObject()?o.getAsJsonObject(key):new JsonObject();
    }
    public static List<Profile> parse(String json,String uuid){
        String id=uuid.replace("-","");
        JsonObject root=JsonParser.parseString(json).getAsJsonObject();
        if(!"true".equals(field(root,"success")))throw new IllegalArgumentException("API 오류");
        List<Profile> out=new ArrayList<>();
        if(!root.has("profiles")||root.get("profiles").isJsonNull())return out;
        for(JsonElement entry:root.getAsJsonArray("profiles")){
            JsonObject p=entry.getAsJsonObject(), member=obj(obj(p,"members"),id);
            if(member.isEmpty())continue;
            String pet="";
            var pets=obj(member,"pets_data").get("pets");
            if(pets!=null&&pets.isJsonArray())for(JsonElement e:pets.getAsJsonArray()){
                var item=e.getAsJsonObject();
                if("true".equals(field(item,"active")))pet=field(item,"type");
            }
            out.add(new Profile(field(p,"profile_id"),field(p,"cute_name"),
                "true".equals(field(p,"selected")),!obj(member,"inventory").isEmpty(),
                field(obj(member,"accessory_bag_storage"),"selected_power"),pet));
        }
        out.sort(Comparator.comparing(Profile::selected).reversed());
        return out;
    }
}
