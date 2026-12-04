package com.esd.project.model;

import com.esd.project.model.auths.EmailConnectionData;
import com.esd.project.model.auths.GoogleOAuthConnectionData;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "kind")
@JsonSubTypes({
		@JsonSubTypes.Type(value = EmailConnectionData.class, name = "EMAIL"),
		@JsonSubTypes.Type(value = GoogleOAuthConnectionData.class, name = "GOOGLE_OAUTH")
})
public interface ConnectionData {
}
