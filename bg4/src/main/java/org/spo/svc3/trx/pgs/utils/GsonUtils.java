package org.spo.svc3.trx.pgs.utils;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import org.spo.svc3.trx.pgs.mdl.PhotoItem;
import java.lang.reflect.Type;

public class GsonUtils {
	
	
	public static Gson getGson() {
		
		Gson gson = new GsonBuilder()
				.setDateFormat("yyyy-MM-dd")
				.registerTypeAdapter(PhotoItem.class, new JsonDeserializer<PhotoItem>() {
					public PhotoItem deserialize(JsonElement json, Type type,
							JsonDeserializationContext context) throws JsonParseException {
						PhotoItem item = new PhotoItem();
						if (json.isJsonPrimitive()) {
							item.setUrl(json.getAsString());
						} else {
							com.google.gson.JsonObject object = json.getAsJsonObject();
							if (object.has("url") && !object.get("url").isJsonNull()) {
								item.setUrl(object.get("url").getAsString());
							}
							if (object.has("leadingLines") && !object.get("leadingLines").isJsonNull()) {
								item.setLeadingLines(object.get("leadingLines").getAsInt());
							}
						}
						return item;
					}
				})
				.create();
		return gson;
	}
	
}
