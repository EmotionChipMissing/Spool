'use strict';
// See PROJECTS.md. Original 13/14-field layers remain valid.
const defaultStyle=[0,0,0,0,0,3,3,3,0,0,0,100,100,'',0,0,0,0,180];
const fx=a=>a?.[14]||defaultStyle;
function styleOf(a){a[13]??=a[6]===3?5:0;return a[14]??=defaultStyle.slice();}
const locked=a=>!!fx(a)[0], invisible=a=>!!fx(a)[1];
const customFaces=new Map();
function typeset(s,o){
 if(!o[4])return s;
 return s.replace(/[0-9۰-۹٠-٩]/g,d=>String.fromCharCode((o[4]===1?48:1776)+(d.charCodeAt(0)&15)));
}
function textFace(a){
 const key=fx(a)[13];
 if(a[6]===1000||key&&!customFaces.has(key))throw Error(t('Import the original font or select a replacement.'));
 return key?'User'+key:'Spool'+(/[\u0600-\u06ff]/.test(a[1])&&a[6]<34?34:a[6]);
}
// Bend a shaped line as narrow strips. This preserves joined Persian glyphs,
// mixed-direction runs, ligatures and combining marks.
function bentText(c,a,w,h){
 const o=fx(a),bottom=o[2]===3,arc=o[18]*Math.PI/180,r=Math.min(w,h)*.438;
 const width=Math.max(2,Math.ceil(r*arc*2)),height=Math.max(2,Math.round(r*.50));
 const strip=makeCanvas(width,height),ctx=strip.getContext('2d');
 if(a[8]){ctx.fillStyle='black';ctx.fillRect(0,0,width,height);}
 ctx.fillStyle=a[8]?'white':'black';drawText(ctx,a,width,height);
 const radius=r-height/4-1;
 for(let i=0;i<width;i+=2){
   const angle=((i+1)/width-.5)*arc*(bottom?-1:1);
   c.save();c.translate(w/2,h/2);c.rotate(angle);
   c.drawImage(strip,i,0,2,height,-.65,(bottom?radius:-radius)-height/4,1.30,height/2);
   c.restore();
 }
}
function advancedLayer(c,a,w,h){
 const [kind,value]=a,o=fx(a),pen=o[5],d=pen/2;
 c.lineWidth=pen;c.lineCap='round';c.lineJoin='round';
 if(kind==='border'){
   if(value==='Dashed')c.setLineDash([pen*3,pen*2]);
   if(value==='Dots')c.setLineDash([.1,pen*2.7]);
   const ring=p=>{
     if(Math.min(w,h)<=2*p)return;
     c.beginPath();
     if(o[8]===1)c.ellipse(w/2,h/2,w/2-p,h/2-p,0,0,Math.PI*2);
     else c.roundRect(p,p,w-2*p,h-2*p,Math.min(w,h)*.08);
     c.stroke();
   };
   ring(d);if(value==='Double')ring(pen*2.7);
   if(value==='Ornate'){
     ring(pen*2.7);
     if(o[8]===1){
       for(let i=0;i<4;i++)for(let j=-1;j<=1;j++){
         const angle=Math.PI*(.25+i*.5)+j*.105;
         c.beginPath();c.arc(w/2+(w/2-2*pen)*Math.cos(angle),h/2+(h/2-2*pen)*Math.sin(angle),pen*(j===0?2:1.2),0,Math.PI*2);c.fill();
       }
     }else for(const x of [pen*3,w-pen*3])for(const y of [pen*3,h-pen*3]){
       c.beginPath();c.arc(x,y,pen*2,0,Math.PI*2);c.fill();
     }
   }
 }else if(kind==='arrow'||kind==='dimension'){
   const k=Math.min(14,w/5,h/2),y=kind==='arrow'?h/2:h-k;
   c.beginPath();c.moveTo(d,y);c.lineTo(w-d,y);c.stroke();
   for(const tip of kind==='arrow'?[1]:[0,1]){
     const x=tip?w:0,z=tip?w-k: k;
     c.beginPath();c.moveTo(x,y);c.lineTo(z,y-k*.64);c.lineTo(z,y+k*.64);c.fill();
   }
   if(kind==='dimension')drawText(c,['text',value||+(w/8).toFixed(3)+' mm',0,0,w,h,2,false,false,1],w,Math.max(1,y-k));
 }else if(kind==='table'){
   const rows=o[6],cols=o[7],u=w/cols,v=h/rows,lines=value.split('\n');
   const padX=Math.max(pen+1,u*.075),padY=Math.max(pen+1,v*.11);
   c.strokeRect(d,d,w-pen,h-pen);c.beginPath();
   for(let j=1;j<cols;j++){c.moveTo(j*u,0);c.lineTo(j*u,h);}
   for(let i=1;i<rows;i++){c.moveTo(0,i*v);c.lineTo(w,i*v);}
   c.stroke();
   for(let i=0;i<rows;i++)(lines[i]||'').split('|').slice(0,cols).forEach((text,j)=>{
     c.save();c.translate(j*u+padX,i*v+padY);
     drawText(c,['text',text.trim(),0,0,u,v,0,i===0,false,1],Math.max(1,u-2*padX),Math.max(1,v-2*padY));c.restore();
   });
 }else if(kind==='ink'){
   for(const path of JSON.parse(value)){
     c.beginPath();path.forEach(([x,y],i)=>c[i?'lineTo':'moveTo'](d+(w-pen)*x/1000,d+(h-pen)*y/1000));c.stroke();
   }
 }else throw Error('Unsupported layer');
}
const processed=new WeakMap();
function photoEdited(o){return o[8]||o[9]||o[10]||o[11]!==100||o[12]!==100||o[14]||o[15]||o[16]||o[17];}
function photo(c,image,o,w,h){
 const [l,t,cw,ch]=o.slice(9,13);
 const sw=image.width*cw/100,sh=image.height*ch/100;
 const k=Math.min(w/sw,h/sh),dw=sw*k,dh=sh*k,x=(w-dw)/2,y=(h-dh)/2;
 c.beginPath();
 if(o[8]===1)c.ellipse(w/2,h/2,dw/2,dh/2,0,0,Math.PI*2);
 else if(o[8]===3){c.moveTo(w/2,y);c.lineTo(w-x,h/2);c.lineTo(w/2,h-y);c.lineTo(x,h/2);c.closePath();}
 else c.roundRect(x,y,dw,dh,o[8]===2?Math.min(dw,dh)*.18:0);
 c.clip();
 const key=o.slice(9,18).join('/')+'/'+w+'/'+h;
 let cached=processed.get(image);
 if(!cached||cached.key!==key){
   const W=Math.max(1,Math.round(dw)),H=Math.max(1,Math.round(dh)),p=makeCanvas(W,H),q=p.getContext('2d');
   q.drawImage(image,image.width*l/100,image.height*t/100,sw,sh,0,0,W,H);
   const img=q.getImageData(0,0,W,H),data=img.data,g=new Float32Array(W*H);
   for(let i=0;i<g.length;i++){
     let j=i*4;g[i]=(data[j]*.299+data[j+1]*.587+data[j+2]*.114)*data[j+3]/255+255-data[j+3];
   }
   const err=new Float32Array(g.length+W+1);
   for(let i=0;i<g.length;i++){
     const x=i%W,y=Math.floor(i/W),v=g[i],j=i*4;
     const blur=((x?g[i-1]:v)+(x<W-1?g[i+1]:v)+(y?g[i-W]:v)+(y<H-1?g[i+W]:v))/4;
     let light=clamp(128+(v-128)*(1+o[16]/100)+o[15]+(v-blur)*o[17]/25,0,255);
     if(o[14]===1)light=light<150?0:255;
     if(o[14]===2){
       const val=clamp(light+err[i],0,255);light=val<128?0:255;
       const e=(val-light)/16;
       if(x+1<W){err[i+1]+=e*7;err[i+W+1]+=e;}
       if(x)err[i+W-1]+=e*3;
       err[i+W]+=e*5;
     }
     if(o[14]===3)light=light<(16*[0,8,2,10,12,4,14,6,3,11,1,9,15,7,13,5][(y%4)*4+x%4]+8)?0:255;
     data[j]=data[j+1]=data[j+2]=light;
   }
   q.putImageData(img,0,0);cached={key,p};processed.set(image,cached);
 }
 c.imageSmoothingEnabled=false;c.drawImage(cached.p,x,y,dw,dh);
}
function guideSnap(a,others,axis,total,threshold){
 const width=a[axis+2],x=a[axis],lo=x+width,options=[];
 const add=(start,ref,markers=[])=>{if(start>=0&&start+width<=total&&Math.abs(start-x)<=threshold)options.push({start,ref,markers});};
 for(const n of [0,.5,1])add(Math.round((total-width)*n),total*n);
 let left,right;
 for(const b of others){
   if(b===a||invisible(b))continue;
   const begin=b[axis],end=begin+b[axis+2];
   for(const v of [begin,end,(begin+end)/2])for(const n of [0,1,.5])add(Math.round(v-width*n),v);
   if(end<=x&&(left==null||end>left))left=end;
   if(begin>=lo&&(right==null||right>begin))right=begin;
 }
 if(left!=null&&right!=null){
   const start=Math.round((left+right-width)/2);
   add(start,null,[[left,start],[start+width,right]]);
 }
 return options.sort((a,b)=>Math.abs(a.start-x)-Math.abs(b.start-x)||b.markers.length-a.markers.length)[0];
}
function spaced(items,axis){
 const layers=items.filter(a=>!locked(a)&&!invisible(a)).sort((a,b)=>a[axis]-b[axis]);
 if(layers.length<3)throw Error(t('Choose at least three visible, unlocked layers.'));
 const span=layers.at(-1)[axis]+layers.at(-1)[axis+2]-layers[0][axis];
 const gap=(span-layers.reduce((n,a)=>n+a[axis+2],0))/(layers.length-1);
 if(gap<0)throw Error(t('Spread the outer layers farther apart.'));
 let x=layers[0][axis];
 return layers.map(a=>{let pos=Math.round(x);x+=gap+a[axis+2];return [a,pos];});
}
