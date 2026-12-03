const PI=Math.PI;
const M={GOLD:['#7A4A00','#D89A1A','#FFD34D','#FFF6C2'],SILVER:['#4A5260','#9AA4B2','#DDE3EA','#FFFFFF'],
BRONZE:['#4E2A12','#A8622E','#E09A62','#FFD7B0'],TOP10:['#0B4F66','#1FA3C9','#7FE3FF','#E6FBFF']};
function hsv(h,s,v){const f=n=>{const k=(n+h/60)%6;return v-v*s*Math.max(0,Math.min(k,4-k,1))};return `rgb(${f(5)*255|0},${f(3)*255|0},${f(1)*255|0})`}
function own(seed){const h=Math.abs(seed)%360;return [hsv(h,.7,.3),hsv(h,.6,.65),hsv(h,.45,.92),hsv(h,.12,1)]}
function alpha(c,a){const x=document.createElement('canvas').getContext('2d');x.fillStyle=c;let s=x.fillStyle;if(s[0]=='#'){const r=parseInt(s.slice(1,3),16),g=parseInt(s.slice(3,5),16),b=parseInt(s.slice(5,7),16);return `rgba(${r},${g},${b},${a})`}return s.replace('rgb(','rgba(').replace(')',`,${a})`)}
const TOP=20,BOT=56,R=27;const cupR=y=>{const t=Math.min(1,Math.max(0,(y-TOP)/(BOT-TOP)));return R*(1-.78*t*t)};
function rnd(seed){let s=seed>>>0||1;return()=>{s^=s<<13;s>>>=0;s^=s>>17;s^=s<<5;s>>>=0;return s/4294967296}}
function draw(cv,tier,seed,angle,time){const x=cv.getContext('2d');const W=cv.width;const u=W/100;x.clearRect(0,0,W,W);
const m=tier=='PLAIN'?own(seed):M[tier];const P=(a,b)=>[a*u,b*u];
const grad=(l,r)=>{const g=x.createLinearGradient(l*u,0,r*u,0);[[0,0],[.18,1],[.36,2],[.44,3],[.54,2],[.78,1],[1,0]].forEach(([s,i])=>g.addColorStop(s,m[i]));return g};
const gradM=(mm,l,r)=>{const g=x.createLinearGradient(l*u,0,r*u,0);[[0,0],[.18,1],[.36,2],[.44,3],[.54,2],[.78,1],[1,0]].forEach(([s,i])=>g.addColorStop(s,mm[i]));return g};
const ga={GOLD:.55,SILVER:.35,BRONZE:.35,TOP10:.25,PLAIN:.12}[tier]*(.85+.15*Math.sin(time*2.4));
let rg=x.createRadialGradient(50*u,42*u,0,50*u,42*u,52*u);rg.addColorStop(0,alpha(m[2],ga));rg.addColorStop(1,'rgba(0,0,0,0)');x.fillStyle=rg;x.beginPath();x.arc(50*u,42*u,52*u,0,7);x.fill();
if(tier=='GOLD'){x.save();x.translate(50*u,40*u);x.rotate(time*18*PI/180);for(let i=0;i<12;i++){const a0=2*PI*i/12,a1=a0+PI/12*.55,L=70*u;let g=x.createRadialGradient(0,0,0,0,0,L);g.addColorStop(0,alpha(m[3],.35));g.addColorStop(1,'rgba(0,0,0,0)');x.fillStyle=g;x.beginPath();x.moveTo(0,0);x.lineTo(L*Math.cos(a0),L*Math.sin(a0));x.lineTo(L*Math.cos(a1),L*Math.sin(a1));x.fill()}x.restore()}
// base
const stone=['#15151B','#2A2A34','#3C3C4A','#55556A'];x.fillStyle=gradM(stone,34,66);x.fillRect(34*u,71*u,32*u,7*u);x.fillStyle=gradM(stone,26,74);x.fillRect(26*u,78*u,48*u,14*u);
x.fillStyle=gradM(tier=='PLAIN'?m:M.GOLD,38,62);x.fillRect(38*u,82*u,24*u,6*u);
// stem
x.fillStyle=grad(41,59);x.beginPath();[[46,BOT-1],[47,64],[41,71],[59,71],[53,64],[54,BOT-1]].forEach(([a,b],i)=>i?x.lineTo(a*u,b*u):x.moveTo(a*u,b*u));x.fill();
x.fillStyle=grad(44,56);x.beginPath();x.ellipse(50*u,62*u,6*u,2*u,0,0,7);x.fill();
const hs=[angle+PI/2,angle+3*PI/2];
const handle=phi=>{x.beginPath();for(let i=0;i<=20;i++){const t=PI*i/20;const y=23+20*(1-Math.cos(t))/2;const d=cupR(y)+12*Math.sin(t);const px=(50+d*Math.sin(phi))*u,py=y*u;i?x.lineTo(px,py):x.moveTo(px,py)}const behind=Math.cos(phi)<0;x.lineCap='round';x.strokeStyle=behind?m[0]:m[1];x.lineWidth=4.5*u;x.stroke();if(!behind){x.strokeStyle=alpha(m[3],.6);x.lineWidth=1.2*u;x.stroke()}};
hs.filter(h=>Math.cos(h)<0).forEach(handle);
// cup
x.beginPath();for(let i=0;i<=24;i++){const y=TOP+(BOT-TOP)*i/24;const px=(50-cupR(y))*u;i?x.lineTo(px,y*u):x.moveTo(px,y*u)}for(let i=24;i>=0;i--){const y=TOP+(BOT-TOP)*i/24;x.lineTo((50+cupR(y))*u,y*u)}x.closePath();x.fillStyle=grad(50-R,50+R);x.fill();
for(let k=0;k<12;k++){const phi=angle+2*PI*k/12;const f=Math.cos(phi);if(f<=.05)continue;x.beginPath();for(let i=0;i<=12;i++){const y=TOP+6+(BOT-TOP-8)*i/12;const px=(50+cupR(y)*Math.sin(phi))*u;i?x.lineTo(px,y*u):x.moveTo(px,y*u)}x.strokeStyle=alpha(m[0],.35*f);x.lineWidth=1.2*u;x.stroke()}
const star=(cx,cy,r,c)=>{x.beginPath();for(let i=0;i<10;i++){const rr=i%2?r*.45:r;const a=-PI/2+PI*i/5;const px=cx+rr*Math.cos(a),py=cy+rr*Math.sin(a);i?x.lineTo(px,py):x.moveTo(px,py)}x.closePath();x.fillStyle=c;x.fill()};
const f=Math.cos(angle);if(f>.05){const y=36;const cx=(50+cupR(y)*.92*Math.sin(angle))*u,cy=y*u;x.save();x.translate(cx,cy);x.scale(f,1);x.translate(-cx,-cy);star(cx,cy,8.5*u,m[0]);star(cx,cy,7*u,tier=='GOLD'?'#FF4D6D':tier=='PLAIN'?m[3]:'#FFFFFF');x.restore()}
x.fillStyle=m[0];x.beginPath();x.ellipse(50*u,TOP*u,R*u,R*.2*u,0,0,7);x.fill();x.strokeStyle=grad(50-R,50+R);x.lineWidth=2.4*u;x.stroke();
hs.filter(h=>Math.cos(h)>=0).forEach(handle);
if(tier=='GOLD'){const cx=50*u,cy=(7+Math.sin(time*2)*2)*u,r=6*u;x.beginPath();x.moveTo(cx-r,cy-r*.2);x.lineTo(cx-r*.55,cy-r*.75);x.lineTo(cx+r*.55,cy-r*.75);x.lineTo(cx+r,cy-r*.2);x.lineTo(cx,cy+r);x.closePath();x.fillStyle='#FF4D6D';x.fill();
for(let k=0;k<6;k++){const phi=angle+2*PI*k/6;const ff=Math.cos(phi);if(ff<=0)continue;const px=cx+r*.8*Math.sin(phi);x.strokeStyle=alpha('#FFC2CF',.7*ff);x.lineWidth=r*.12;x.beginPath();x.moveTo(px,cy-r*.2);x.lineTo(cx,cy+r);x.stroke()}x.fillStyle='#FFC2CF';x.beginPath();x.arc(cx-r*.3,cy-r*.4,r*.18,0,7);x.fill()}
const n={GOLD:14,SILVER:7,BRONZE:5,TOP10:3,PLAIN:0}[tier];const rr=rnd(seed);for(let i=0;i<n;i++){const px=(8+rr()*84)*u,py=(4+rr()*70)*u;const tw=Math.sin(time*(2+rr()*3)+rr()*6.3);const s=(2.5+rr()*3)*u*tw;if(tw>0){x.beginPath();x.moveTo(px,py-s);x.quadraticCurveTo(px,py,px+s,py);x.quadraticCurveTo(px,py,px,py+s);x.quadraticCurveTo(px,py,px-s,py);x.quadraticCurveTo(px,py,px,py-s);x.fillStyle=m[3];x.fill()}}}
