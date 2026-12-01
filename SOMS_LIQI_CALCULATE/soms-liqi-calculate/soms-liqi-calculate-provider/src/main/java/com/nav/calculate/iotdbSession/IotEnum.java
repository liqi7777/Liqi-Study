package com.nav.calculate.iotdbSession;

import lombok.Getter;

@Getter
public enum IotEnum {
    SPACE(".", "连接符"),
    ROOT("root", "用户组"),
    LN("ln", "数据组");

    private String pathPrefix;
    private String docs;

    IotEnum(String pathPrefix, String docs) {
        this.pathPrefix = pathPrefix;
        this.docs = docs;
    }
}
