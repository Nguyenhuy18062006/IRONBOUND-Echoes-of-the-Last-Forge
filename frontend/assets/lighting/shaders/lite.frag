#ifdef GL_ES
precision mediump float;
#endif
uniform sampler2D u_texture;
uniform vec3 u_ambient;
uniform vec3 u_lightRGB;
varying vec4 v_color;
varying vec2 v_uv;
varying vec2 v_light;
void main(){
    vec4 src = texture2D(u_texture,v_uv);
    float f = clamp(1.0-dot(v_light,v_light),0.0,1.0);
    gl_FragColor = vec4(min(src.rgb*(u_ambient+u_lightRGB*f*f),vec3(1.0)),src.a)*v_color;
}
