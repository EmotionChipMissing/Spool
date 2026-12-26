// Document positions use the same eight units/mm grid as Spool on Android.
'use strict';
const clamp=(v,l,h)=>Math.max(l,Math.min(h,v)), clone=structuredClone;
const makeCanvas=(w,h)=>Object.assign(document.createElement('canvas'),{width:w,height:h});
const stocks=['White','Rainbow stars','Blue stars','Transparent','Pink clouds','Mint clouds','Yellow','Khaki'];
const stockStyle=n=>['#fff','url(content/stock/1.png) center/100% 100%','url(content/stock/2.png) center/100% 100%',
 'var(--gel-swatch)',
 'url(content/stock/4.png) center/100% 100%','url(content/stock/5.png) center/100% 100%','#fff562','#f6d2b8'][n||0];
function paperSurface(node,finish,round){
  node.classList.toggle('gel',finish===3);
  node.classList.toggle('gelRound',finish===3&&!!round);
  node.style.background=finish===3?'':stockStyle(finish);
}
function drawMiniature(canvas,design){
  canvas.width=design[1]*8;canvas.height=design[2]*8;
  if(design[9]===3)paperSurface(canvas,3,design[3]);
  return drawDocument(canvas.getContext('2d'),design,1);
}
const images=new Map();
async function loadPicture(src){
  if(images.has(src))return images.get(src);
  const image=new Image();
  if(src==='nidec')image.src='content/nidec.png';
  else if(/^data:image\/(jpeg|png|webp);base64,/.test(src))image.src=src;
  else throw Error('Unsupported picture');
  await image.decode();images.set(src,image);return image;
}
async function loadPictures(d){
  for(const a of d[4])if(a[0]==='picture'||a[12])await loadPicture(a[12]?'nidec':a[1]);
}
const simple={
 Screw:[[4,'M0 0']], Beans:[[4,'M0 0']], Leaf:[[6,'M18 79Q1 26 91 9Q84 101 18 79L68 34M18 79L9 89']],
 Heart:[[0,'M50 90C-48 24 31 -13 50 27C69 -13 148 24 50 90']],
 'Wi-Fi':[[10,'M3 32Q50 -8 97 32M19 54Q50 27 81 54M34 75Q50 61 66 75'],[0,50,90,7]],
 Smile:[[6,50,50,45],[6,'M27 61Q50 94 73 61M35 32V42M65 32V42']]
};
function part(c,name){
  c.lineCap=c.lineJoin='round';
  if(name==='Screw'){
    c.translate(50,50);c.rotate(-Math.PI/4);c.lineWidth=5;
    c.stroke(new Path2D('M-23 -50H23V-27H-23ZM-13 -26V44L-7 50H7L13 44V-26'));
    c.lineWidth=4;
    for(let i=-12;i<=13;i+=8)c.stroke(new Path2D('M'+i+' -50v10'));
    for(let i=-21;i<=39;i+=10)c.stroke(new Path2D('M-14 '+(i+7)+'l28 -7'));
    return;
  }
  if(name==='Beans'){
    for(const [x,y,a] of [[67,58,.73],[34,40,.51]]){
      c.save();c.translate(x,y);c.rotate(a);
      c.strokeStyle='white';c.lineWidth=6;c.beginPath();c.ellipse(0,0,23,39,0,0,7);c.stroke();c.fill();
      c.stroke(new Path2D('M3 -39C-18 1 18 -2 -4 40'));c.restore();
    }
    return;
  }
  for(const op of catalog.parts[name]||simple[name]||[]){
    if(op[0]==='T'){
      c.font='bold '+op[3]+'px sans-serif';c.textAlign='center';c.textBaseline='middle';
      c.fillText(op[4],op[1],op[2]);continue;
    }
    let p;
    if(op.length===4){p=new Path2D();p.arc(op[1],op[2],op[3],0,2*Math.PI);}
    else p=new Path2D(op[1]);
    if(op[0]){c.lineWidth=op[0];c.stroke(p);}
    else c.fill(p,op[2]===true?'evenodd':'nonzero');
  }
}
function drawText(c,a,w,h){
  const o=fx(a),value=typeset(a[1],o),lines=o[2]===1?[...value]:value.split('\n');
  const persian=/[\u0600-\u06ff]/.test(value),face=persian&&a[6]<34?34:a[6];
  const first=value.match(/\p{L}/u)?.[0]||'';
  c.direction=o[3]===1?'ltr':o[3]===2||/[\u0600-\u06ff]/.test(first)?'rtl':'ltr';c.textAlign='left';c.textBaseline='alphabetic';
  c.font=(a[7]?'bold ':'')+'100px '+textFace(a)+', Spool34, sans-serif';
  c.letterSpacing=(persian?0:a[13]??(face===3?5:0))+'px';
  const dim=lines.map(s=>c.measureText(s));
  const ascent=Math.max(68,...dim.map(m=>m.actualBoundingBoxAscent));
  const descent=Math.max(3,...dim.map(m=>m.actualBoundingBoxDescent));
  const step=Math.max(111,ascent+descent+16), extent=step*(lines.length-1)+ascent+descent;
  const widths=dim.map(m=>Math.max(1,m.actualBoundingBoxLeft+m.actualBoundingBoxRight));
  const pad=a[8]?Math.min(w,h)*.1:0;
  const k=Math.min((w-2*pad)/(Math.max(...widths)+5),(h-2*pad)/Math.max(extent+8,100));
  c.scale(k,k);
  lines.forEach((s,i)=>c.fillText(s,pad/k+2+dim[i].actualBoundingBoxLeft+
      ((w-2*pad)/k-widths[i]-4)*a[9]/2,(h/k-extent)/2+ascent+i*step));
}
function drawCode(c,a,w,h){
  let qr=a[0]==='qr', matrix, size;
  if(qr){
    const q=qrcode(0,'M');q.addData(a[1]);q.make();
    size=q.getModuleCount()+8;matrix=(x,y)=>q.isDark(y-4,x-4);
  }else{
    if(!/^[\x20-\x7e]{1,80}$/.test(a[1]))throw Error('Use up to 80 printable ASCII characters.');
    const data={};JsBarcode(data,a[1],{format:'CODE128',displayValue:false});
    const bars=data.encodings.map(e=>e.data).join('');
    size=bars.length+20;matrix=x=>bars[x-10]==='1';
  }
  const k=Math.floor((qr?Math.min(w,h):w)/size);
  if(k<1)throw Error('Code too small. Enlarge it or shorten its contents.');
  const ox=Math.round((w-size*k)/2),oy=qr?Math.round((h-size*k)/2):0;
  const bar=qr?k:Math.round(a[10]?h*.62:h);
  for(let y=qr?4:0;y<(qr?size-4:1);y++)for(let x=qr?4:10;x<size-(qr?4:10);x++)
    if(matrix(x,y))c.fillRect(ox+x*k,oy+y*bar,k,bar);
  if(!qr&&a[10]){c.translate(0,bar+2);drawText(c,['text',a[1],0,0,w,h,2,false,false,1],w,h-bar-2);}
}
function drawLayer(c,a,scale){
  let [kind,value,x,y,bw,bh]=a,turn=a[11]||0;
  let w=turn%2?bh:bw,h=turn%2?bw:bh;
  c.translate(x+bw/2,y+bh/2);c.rotate(turn*Math.PI/2);c.translate(-w/2,-h/2);
  c.beginPath();c.rect(0,0,w,h);c.clip();c.fillStyle=c.strokeStyle='#000';
  if(a[8]){if(kind!=="text"||fx(a)[2]<2)c.fillRect(0,0,w,h);c.fillStyle=c.strokeStyle='#fff';}
  if(kind==='picture'||a[12]){
    const img=images.get(a[12]?'nidec':value);
    if(!img)throw Error('Image unavailable. Reinsert it before printing.');
    if(kind==='picture'&&!a[12]&&photoEdited(fx(a)))return photo(c,img,fx(a),w,h);
    const crop=a[12]||[0,0,img.width,img.height], k=Math.min(w/crop[2],h/crop[3]);
    const dw=crop[2]*k,dh=crop[3]*k;
    c.imageSmoothingEnabled=!a[12];c.drawImage(img,...crop,(w-dw)/2,(h-dh)/2,dw,dh);
  }else if(kind==='text')fx(a)[2]>=2?bentText(c,a,w,h):drawText(c,a,w,h);
  else if(kind==='qr'||kind==='barcode'){
    c.scale(1/scale,1/scale);
    drawCode(c,a,Math.round(w*scale),Math.round(h*scale));
  }else if(!['symbol','art','shape'].includes(kind))advancedLayer(c,a,w,h);
  else if(kind==='symbol'||kind==='art'||catalog.parts[value]){
    if(kind==='shape')c.scale(w/100,h/100);
    else {let side=Math.min(w,h);c.translate((w-side)/2,(h-side)/2);c.scale(side/100,side/100);}
    part(c,value);
  }else if(kind==='shape'){
    const d=Math.min(2.5,w/12,h/12);c.lineWidth=2*d;
    if(value==='Box')c.strokeRect(d,d,w-2*d,h-2*d);
    else if(value==='Circle'||value==='Dot'){
      c.beginPath();c.ellipse(w/2,h/2,w/2-d,h/2-d,0,0,Math.PI*2);value==='Dot'?c.fill():c.stroke();
    }else c.fillRect(0,0,w,h);
  }
}
function drawDocument(c,d,scale,strict=false){
  c.save();c.scale(scale,scale);
  if(d[3]){c.beginPath();c.arc(d[1]*4,d[2]*4,d[1]*4,0,Math.PI*2);c.clip();}
  let issue='';
  for(const a of d[4]){
    if(invisible(a))continue;
    c.save();
    try {drawLayer(c,a,scale);}
    catch(e){issue=e.message||String(e);if(strict)throw Error(issue);}
    finally{c.restore();}
  }
  c.restore();return issue;
}
function validate(d,m){
  if(!Number.isInteger(d[1])||d[1]<20||d[1]>m.max)throw Error(t('Length')+' · 20–'+m.max+' '+t('mm')+' · '+m.id);
  if(!Number.isInteger(d[2])||d[2]<10||d[2]>150)throw Error(t('Height must be 10–150 mm in Spool.'));
  if(d[3]&&d[1]!==d[2])throw Error(t('A round label needs equal sides.'));
}
// Position the original drawing on a separate piece of paper. Clamp to
// the printable area before centering, with no change to the saved layers.
function fitStock(d,m,stock,enlarge){
  validate(stock,m);
  const w=Math.min(stock[1],m.dots===384||m.dpi===300?48:72);
  const h=stock[3]?w:stock[2];
  const k=Math.min(enlarge?Infinity:1,stock[3]&&!d[3]?w/Math.hypot(d[1],d[2]):Math.min(w/d[1],h/d[2]));
  const x=4*(w-k*d[1]),y=4*(h-k*d[2]);
  const paper=clone(d);paper[1]=w;paper[2]=h;paper[3]=stock[3];
  for(const a of paper[4]){
    a[2]=Math.round(x+k*a[2]);a[3]=Math.round(y+k*a[3]);
    a[4]=Math.max(1,Math.min(w*8-a[2],Math.round(k*a[4])));
    a[5]=Math.max(1,Math.min(h*8-a[3],Math.round(k*a[5])));
  }
  return paper;
}
function proof(d,m,settings,stock=d,enlarge=false){
  d=fitStock(d,m,stock,enlarge);
  validate(d,m);
  const high=m.dpi===300, pixels=mm=>Math.round(mm*(high?300/25.4:8));
  const width=m.id==='M221'||m.continuous?m.dots:Math.min(m.dots,pixels(d[1]));
  const height=pixels(d[2]);
  const paper=makeCanvas(width,height),c=paper.getContext('2d',{willReadFrequently:true});
  c.fillStyle='#fff';c.fillRect(0,0,width,height);
  if(settings.flip){c.translate(width,height);c.rotate(Math.PI);}
  const scale=Math.min(pixels(d[1])/(8*d[1]),width/(8*d[1]),height/(8*d[2]));
  c.translate(Math.round((width-d[1]*8*scale)/2),Math.round((height-d[2]*8*scale)/2));
  const cal=calibration(m,stock);
  if(!settings.testCard)c.translate(Math.round(cal.x*scale),Math.round(cal.y*scale));
  drawDocument(c,d,scale,true);
  const img=c.getImageData(0,0,width,height),p=img.data;
  const bits=new Uint8Array(width/8*height);
  const diffusion=settings.dither?new Float32Array(width*height+width+1):null;
  let ink=0;
  for(let i=0;i<width*height;i++){
    const j=i*4,lum=(p[j]*299+p[j+1]*587+p[j+2]*114)/1000;
    const level=diffusion?clamp(lum+diffusion[i]+128-settings.darkness,0,255):lum;
    const black=level<(diffusion?128:settings.darkness);
    p[j]=p[j+1]=p[j+2]=black?0:255;
    if(black){bits[i>>3]|=128>>(i%8);ink++;}
    if(diffusion&&lum!==0&&lum!==255){
      let e=(level-(black?0:255))/16,x=i%width;
      if(x+1<width){diffusion[i+1]+=e*7;diffusion[i+width+1]+=e;}
      if(x)diffusion[i+width-1]+=e*3;
      diffusion[i+width]+=e*5;
    }
  }
  if(!ink)throw Error(t('The label has no black dots.'));
  c.putImageData(img,0,0);
  let raw='';
  for(let i=0;i<bits.length;i+=8192)raw+=String.fromCharCode(...bits.subarray(i,i+8192));
  // Show the physical backing. Full-width wire padding stays in the packet.
  const sheet=makeCanvas(pixels(m.continuous?m.max:stock[1]),height),ctx=sheet.getContext('2d');
  ctx.fillStyle='white';ctx.fillRect(0,0,sheet.width,height);
  ctx.drawImage(paper,Math.floor((sheet.width-width)/2),0);
  return {paper:sheet,job:{width,height,bits:btoa(raw)}};
}
function batchRows(d,field,input,numbering){
  const values=input.split(/[\n\r,;،؛\t]/).map(s=>s.trim()).filter(Boolean);
  if(!values.length||values.length>100)throw Error(t('Enter 1–100 values.'));
  let bin=d[4].findIndex((a,i)=>i!==field&&!invisible(a)&&!locked(a)&&a[0]==='text'&&/^(BIN  )?[A-Z]\d{2,5}$/.test(a[1]));
  return values.map((value,index)=>{
    if([...value].length>128)throw Error(t('Use up to 128 characters per value.'));
    let copy=clone(d),layers=copy[4];layers[field][1]=value;layers[field][12]=false;
    if(bin>=0&&numbering){
      const initial=layers[bin][1],next=initial.replace(/\d+$/,s=>String(+s+index).padStart(s.length,'0'));
      layers.forEach((a,i)=>{
        if(!locked(a)&&(i===bin||(i!==field&&a[0]==='barcode'&&a[1]===initial))){a[1]=next;a[12]=false;}
      });
    }
    return copy;
  });
}
