package com.ramongodos.gamevault.seguridad;

import java.util.List;

public record AuthMeResponse(
    String username,
    List<String> roles
) {

}
