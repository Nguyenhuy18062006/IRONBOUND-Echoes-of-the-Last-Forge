#ifdef GL_ES
precision mediump float;
#endif
uniform sampler2D u_texture;
uniform sampler2D u_material;
uniform vec3 u_ambient;
uniform vec3 u_lightRGB;
uniform float u_flipX;
uniform float u_glow;
varying vec4 v_color;
varying vec2 v_uv;
varying vec2 v_light;
void main(){
    vec4 albedo = texture2D(u_texture,v_uv);
    vec3 mat = texture2D(u_material,v_uv).rgb;
    vec2 xy = (mat.rg * 2.0 - 1.0) * vec2(u_flipX,1.);
    vec3 normal = vec3(xy,sqrt(max(0.0,1.0-dot(xy,xy))));
    float falloff = clamp(1.0-dot(v_light,v_light),0.0,1.0);
    vec3 dir = normalize(vec3(v_light,0.38));
    float diff = max(0.0,dot(normal,dir));
    vec3 light = u_ambient + u_lightRGB * (falloff*falloff) * (0.2 + 0.8*diff);
    vec3 rgb = albedo.rgb * light + albedo.rgb * mat.b * u_glow;
    gl_FragColor = v_color * vec4(min(rgb,vec3(1.0)),albedo.a);
}
