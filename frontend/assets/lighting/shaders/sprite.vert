#ifdef GL_ES
precision mediump float;
#endif
// SpriteBatch, unmodified libGDX attribute convention, y up.
#ifdef GL_ES
attribute highp vec4 a_position;
uniform highp mat4 u_projTrans;
#else
attribute vec4 a_position;
uniform mat4 u_projTrans;
#endif
attribute vec4 a_color;
attribute vec2 a_texCoord0;
uniform vec2 u_lightXY;
uniform float u_invRadius;
varying vec4 v_color;
varying vec2 v_uv;
varying vec2 v_light;
void main(){
    v_uv = a_texCoord0;
    v_color = a_color;
    v_color.a *= 255.0/254.0;
    v_light = (u_lightXY - a_position.xy) * u_invRadius;
    gl_Position = u_projTrans * a_position;
}
