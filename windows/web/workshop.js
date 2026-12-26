'use strict';
let sentSoFar=0,testSheet=false;
const toolLabels={arrow:'Arrow',dimension:'Dimension',border:'Border',table:'Table',ink:'Freehand'};
const layerName=a=>t(toolLabels[a[0]]||nameOf(a))||t(typeOf(a));
const opts=(id,list,value)=>`<select id="${id}">${list.map((v,i)=>`<option value="${i}" ${+value===i?'selected':''}>${esc(t(v))}</option>`).join('')}</select>`;
const txt=(id,value='',max=80)=>`<input dir="auto" id="${id}" maxlength="${max}" value="${esc(value)}">`;
const param=(id,name,val)=>field(name,txt(id,val));
const row=(...parts)=>'<div class="flex">'+parts.join('')+'</div>';
function makeLayer(kind,v,x,y,w,h,face=0,bold=false,inv=false,align=1){
 return [kind,v,x,y,w,h,face,bold,inv,align,false,0,false];
}
function resistorValues(n,min,max){
 if(![12,24,48,96,192].includes(n)||!(min>0&&max>=min&&max<=1e9))throw Error(t('Check the resistance range.'));
 const values=[];
 for(let p=-2;p<=9;p++)for(let i=0;i<n;i++){
   let step=n<=24?[10,11,12,13,15,16,18,20,22,24,27,30,33,36,39,43,47,51,56,62,68,75,82,91][i*24/n]*10:Math.round(100*Math.pow(10,i/n));
   if(n===192&&step===919)step=920;
   const v=+(step*10**(p-2)).toPrecision(8);if(v<min||v>max)continue;
   const k=v>=1e9?9:v>=1e6?6:v>=1000?3:0;
   values.push(+(v/10**k).toPrecision(5)+' '+['','k','M','G'][k/3]+'Ω');
 }
 if(!values.length)throw Error(t('Check the resistance range.'));
 return values;
}
const workshopNames=['Resistor','Integrated circuit','Battery','Datasheet QR'];
function workshop(mode=0){
 mode=+mode;
 const top=`<div class="options">${workshopNames.map((name,i)=>actButton('workshop:'+i,name,i===mode)).join('')}</div>`;
 const forms=[
   field('Series',opts('seq',['E12','E24','E48','E96','E192'],0))+
   row(param('from','Minimum Ω','1000'),param('to','Maximum Ω','10000'))+
   row(param('tol','Tolerance','1%'),param('watts','Power','1/4 W'))+row(param('pack','Package','Axial'),param('startBin','First bin','A01'))+
   '<div class="hint" id="range"></div>'+field('Batch',inputNumber('chunk',1,1,1)),
   row(param('part','Part number','NE555'),param('pack','Package','DIP'))+row(param('pins','Pins','8'),param('maker','Manufacturer','TI'))+param('detail','Function','Timer'),
   row(param('part','Battery','18650'),param('pack','Chemistry','Li-ion'))+row(param('volts','Voltage','3.7 V'),param('power','Capacity','3000 mAh'))+param('detail','Date',''),
   param('part','Part number','NE555')];
 show('Workshop',top+forms[mode]+(mode?field('Datasheet URL',txt('url','',256)):'')+button('generate:'+mode,'Create label','plus','primary'),540);
 if(!mode){
   const recalc=()=>{
     try{
       const all=valuesFromForm(),n=Math.ceil(all.length/100),chunk=el('chunk');
       chunk.max=n;chunk.value=clamp(+chunk.value,1,n);chunk.parentElement.hidden=n===1;
       const batch=all.slice((+chunk.value-1)*100,+chunk.value*100);
       el('range').textContent=all.length+' · '+t('Labels')+'   /   '+batch[0]+' – '+batch.at(-1)+'   ·   '+chunk.value+' / '+n;
     }catch(e){el('range').textContent=e.message;}
   };
   for(const id of ['from','to','seq','chunk'])el(id).oninput=recalc;recalc();
 }
}
const valuesFromForm=()=>resistorValues(12*2**+el('seq').value,...['from','to'].map(id=>+typeset(el(id).value,[0,0,0,0,1]).replace('٫','.')));
function partsLabel(mode,head,part,spec,detail,url){
 const w=url?212:364;
 return [part,50,30,false,[
  makeLayer('text',head,14,12,372,45,2,true,true),
  makeLayer('text',part,16,75,w,68,0,true,false,0),
  makeLayer('text',spec,16,150,w,37,2,false,false,0),
  makeLayer('text',detail,16,191,w,34,0,false,false,0),
  ...(url?[makeLayer('qr',url,234,72,152,152)]:[])].filter(a=>a[1]),'Electronics',1,'',false,0];
}
function datasheet(s){
 if(!/^https?:\/\/[^\s]+$/i.test(s)||!URL.canParse(s)||new URL(s).username)throw Error(t('Enter a datasheet URL.'));
 return s;
}
async function generate(mode){
 const get=k=>el(k)?.value.trim()||'';
 let d,values;
 if(+mode===0){
   const offset=(+get('chunk')-1)*100;
   if(!Number.isInteger(+get('chunk'))||offset<0)throw Error(t('Check the resistance range.'));
   values=valuesFromForm().slice(offset,offset+100);if(!values.length)throw Error(t('Check the resistance range.'));
   d=clone(catalog.templates[50]);const ls=d[4],bin=typeset(get('startBin'),[0,0,0,0,1]).toUpperCase();
   if(!/^[A-Z]\d\d$/.test(bin))throw Error('A01 … Z99');
   ls[1][1]=bin[0]+String(+bin.slice(1)+offset).padStart(2,'0');
   ls[0][1]=get('pack')||'RESISTOR';ls[5][1]=values[0];ls[6][1]=[get('tol'),get('watts')].filter(Boolean).join(' · ');
 }else{
   if(!get('part'))throw Error(t('Part number'));
   const url=get('url')||+mode===3?datasheet(get('url')):'';
   const spec=+mode===1?[get('pack'),get('pins')+' '+t('Pins')]:[get('volts'),get('power')];
   d=partsLabel(+mode,get('maker')||get('pack')||'DATASHEET',get('part'),+mode===3?'DATASHEET':spec.join(' · '),get('detail'),url);
 }
 close();await editDocument(d);original='';mark(true);saveDraft();
 if(values&&values.length>1){select(5);printDialog(true);el('values').value=values.join('\n');refreshProof();}
}
const calKey=(m,s)=>['cal',m.id,s[1],s[2],+s[3],doc?.[9]||0].join('/');
const calibration=(m,s)=>JSON.parse(localStorage.getItem(calKey(m,s))||'{"x":0,"y":0}');
let calibrating,calRun;
function calibrate(){
 const stock=printStock();validate(stock,profile());
 calibrating=stock;calRun={...runDetails(),values:el("values").value,copies:el("copies").value,index:batchIndex};
 const cal=calibration(profile(),stock);
 show('Calibrate printer',`<div class="hint">${current} · ${dimensions(stock)} · ${t(stocks[doc[9]||0])}</div>
 <p>${t('Print one target. Measure the cross from the center, then enter the correction. Positive moves right or down.')}</p>
 ${targetChoices()}${button('target','Print one target','printer','btn')}
 ${row(field('X · mm',inputNumber('calX',cal.x/8,-5,5,.125)),field('Y · mm',inputNumber('calY',cal.y/8,-5,5,.125)))}
 ${field('Darkness',inputNumber('calDark',cal.dark||prefsPrint.darkness,45,230))}
 ${button('applyCal','Apply','check','primary')}`);refreshTargets().catch(report);
}
function targetCard(s){
 const w=s[1]*8,h=s[2]*8;
 const layers=[makeLayer('border','Dashed',8,8,w-16,h-16),makeLayer('shape','Line',w/2-1,12,2,h-24),makeLayer('shape','Line',12,h/2-1,w-24,2)];
 styleOf(layers[0])[8]=+s[3];
 if(h>=144)layers.push(makeLayer('text','1/4   10 kΩ',w/4,18,w/2,36,2));
 for(let i=1;i<=5;i++)layers.push(makeLayer('shape','Line',w/2+6+9*i,h/2+7,i,Math.min(27,h/4)));
 return ['Calibration',s[1],s[2],s[3],layers,'Mine',1,'',false,0];
}
async function printTarget(){
 const dest=pickTarget();if(!dest||dest.model&&dest.model!==current)throw Error(t('Choose printer'));
 const job=proof(targetCard(calibrating),profile(),{testCard:true,darkness:+el('calDark').value}).job;
 printing=true;dialog.querySelectorAll('button,select').forEach(b=>b.disabled=true);
 try{await host('print',{model:current,target:dest.key,name:dest.name,jobs:[job]});toast(t('Check the paper before printing again.'));}
 finally{printing=false;dialog.querySelectorAll('button,select').forEach(b=>b.disabled=false);}
}
function applyCal(){
 if(!['calX','calY','calDark'].every(k=>el(k).value&&el(k).checkValidity()))throw Error('±5 mm · 45–230');
 localStorage.setItem(calKey(profile(),calibrating),JSON.stringify({x:+el('calX').value*8,y:+el('calY').value*8,dark:+el('calDark').value}));
 printDialog(calRun.multi);el('field').value=calRun.field;el('copies').value=calRun.copies;el('enlarge').checked=calRun.enlarge;
 el('number').checked=calRun.number;el('values').value=calRun.values;batchIndex=calRun.index;el('stockPanel').dataset.cal='';
 el('stockWidth').value=calibrating[1];el('stockHeight').value=calibrating[2];el('stockRound').checked=calibrating[3];refreshProof();
}
Object.assign(actions,{workshop,generate,calibrate,target:printTarget,applyCal});
