// Runs in a disposable, isolated WebView profile. The native send operation is disabled.
async function selfTest(){
 const logs=[];
 const check=(v,name)=>{if(!v)throw Error(name);logs.push('PASS '+name);};
 const capture=(name,size,delay)=>host('capture',{name,size,delay});
 const fire=(id,val)=>{const a=el(id);a.value=val;a.dispatchEvent(new Event('input',{bubbles:true}));};
 const click=key=>{const b=$('[data-act="'+key+'"]');if(!b)throw Error('Missing button '+key);b.click();};
 const pause=(ms=150)=>new Promise(resolve=>setTimeout(resolve,ms));
 try{
  current='M220';fa=night=false;home();await document.fonts.ready;
  await capture('home',[1280,828]);
  check(catalog.fonts.length===44&&catalog.symbols.length===144&&catalog.templates.length===145,'44 fonts, 144 symbols, 145 templates');
  fire('find','resistor');check(!!$('[data-act="open:50"]'),'Search');
  const search=el('find');
  check(motionPreference.matches||resultTimeline?.isActive()||resultTimeline?.duration()>0,'Search animates visible results');
  if(!motionPreference.matches)await capture('reflow',undefined,55);
  await pause(390);
  click('night');
  const firstWave=themeTransition;
  if(firstWave){
    await firstWave.ready;
    const flight=Array.from(document.styleSheets[0].cssRules).find(rule=>rule.name==='sparkFlight');
    check(flight?.cssRules?.length===3,'Sunburst has launch, flare and fade frames');
    await capture('wave',undefined,90);
    await firstWave.finished;
  }
  check(night&&search===el('find')&&search.value==='resistor'&&document.documentElement.classList.contains('dark'),'Theme switch retains search and changes palette');
  check(!$('.sunburst')&&(!firstWave||!themeTransition),'No overlay left behind');
  click('night');
  if(themeTransition)await themeTransition.finished;
  check(!night&&!document.documentElement.classList.contains('dark'),'Light palette restored');
  click('templates');await pause(450);
  const workspace=$('.workspace');
  workspace.scrollTop=405;
  const offset=workspace.scrollTop;
  click('night');await pause(95);click('night');await pause(650);
  check(offset>0&&workspace.scrollTop===offset&&!night&&!$('.wave-ring'),'Fast theme reversal preserves scroll position and clears the rim');
  workspace.scrollTop=0;
  fire('find','nidec');fire('find','');fire('find','resistor');
  await pause(440);
  check(!!$('[data-act="open:50"]')&&!$('.departing')&&!$('#cards button[style*="transform"]'),'Rapid results settle and old cards are removed');
  click('group:2');check($$('#cards .tile').length===30,'RF group');
  click('group:1');check($$('#cards .tile').length===50,'Electronics group');
  click('open:50');await pause();
  click('select:5');await capture('editor');
  check(layer()[1]==='10 kΩ','Template layer selection');
  const firstLayer=clone(layer()),initialDoc=JSON.stringify(doc);
  const oldRaster=proof(doc,profile(),prefsPrint).job.bits;
  click('place:left');click('place:top');
  check(layer()[2]===0&&layer()[3]===0,'Align to top and left edges');
  check(proof(doc,profile(),prefsPrint).job.bits!==oldRaster,'Alignment changes the print raster');
  click('place:right');click('place:bottom');
  check(layer()[2]+layer()[4]===400&&layer()[3]+layer()[5]===200,'Align to right and bottom edges');
  click('place:both');
  const centered=JSON.stringify(doc),depth=past.length;
  click('place:center');click('place:middle');
  check(past.length===depth&&JSON.stringify(doc)===centered&&layer()[2]===Math.round((400-layer()[4])/2)&&layer()[3]===Math.round((200-layer()[5])/2),'Center both and skip redundant undo checkpoints');
  click('undo');click('redo');check(JSON.stringify(doc)===centered,'Undo and redo alignment');
  const other=clone(doc[4][0]);
  el('alignReference').value='0';el('alignReference').dispatchEvent(new Event('change'));click('place:left');
  check(layer()[2]===other[2]&&layer()[9]===firstLayer[9]&&JSON.stringify(other)===JSON.stringify(doc[4][0]),'Reference stays fixed and text justification is unchanged');
  for(let i=past.length;i>0;i--)click('undo');
  check(JSON.stringify(doc)===initialDoc,'Alignment undo restores untouched template');
  const prevDoc=doc;doc=['round',40,40,true,[]];reference=-1;
  check(alignedPosition(['shape','Box',120,64,80,192],'left')[0]===32&&alignedPosition(['shape','Box',120,64,80,192],'right')[0]===208,'Chords keep outside corners on round paper');
  doc=prevDoc;select(5);
  click('rotate');click('place:bottom');
  check(layer()[3]+layer()[5]===200&&layer()[11]===1,'Align a turned layer using its rotated height');
  click('undo');click('undo');
  check(proof(doc,profile(),prefsPrint).job.bits===oldRaster,'Undo restores the original raster');
  fire('value','1 kΩ');check(layer()[1]==='1 kΩ'&&dirty,'Edit field');
  click('undo');check(layer()[1]==='10 kΩ','Undo');click('redo');check(layer()[1]==='1 kΩ','Redo');
  click('copy');click('rotate');click('delete');check(doc[4].length===7,'Layer copy, rotation and removal');
  click('save');fire('saveName','Desktop sample');await saveNow();
  const id=docId;check(library.some(r=>r.id===id),'IndexedDB save');
  leave();click('saved');click('library:0');await pause();check(docId===id,'Reopen');
  await storage('delete',id);await reload();
  select(5);click('fonts');await capture('fonts');fire('fontSearch','sans');await pause(390);check(!!$('#fontList button')&&!$('.departing'),'Font search animation settles');click('close');
  click('preview');click('multi');fire('values','1k,10k');
  check(rows.length===2&&rows[1][4][1][1]==='A02'&&rows[1][4][5][1]==='10k','Batch order and drawer increment');
  click('next');await pause();await capture('batch');
  el('stockPanel').open=true;
  fire('stockHeight','50');
  check(presentProof.job.height===400&&doc[2]===25,'Separate 50 mm stock preserves a 25 mm design');
  fire('stockWidth','76');check(el('send').disabled&&!presentProof,'Incompatible loaded paper rejected');
  fire('stockWidth','50');fire('stockHeight','25');
  check(presentProof.job.bits===jobsFor(rows)[1].bits,'Preview agrees with actual batch data');
  el('stockPanel').open=false;
  check(!el('printError').textContent&&presentProof?.paper,'Visible batch proof');
  await exportImage();close();
  for(const m of models){
    current=m.id;
    const jobs=jobsFor(rows);
    const packets=await host('testJob',{model:m.id,match:m.id,jobs});
    check(packets.length===2&&packets[0].checksum!==packets[1].checksum,m.id+' batch through native encoder');
    let rejected=false;try{await host('testJob',{model:m.id,match:'unsupported',jobs});}catch{rejected=true;}
    if(!rejected)throw Error('Mismatch accepted for '+m.id);
    for(const input of [[19,40],[m.max+1,60],[20,9],[20,151]]){
      let failed=false;try{validate(['',...input,false],m);}catch{failed=true;}
      if(!failed)throw Error('Invalid size accepted');
    }
  }
  check(true,'All profiles reject mismatches and invalid sizes');
  current='M02S';let p=proof(doc,profile(),prefsPrint);check(p.job.height===295&&p.job.width===576,'300 dpi resolution');
  check(transferLabel({kind:'Bluetooth',model:'M220'})==='M220 replied'&&transferLabel({kind:'Windows RAW',model:'M220'})==='Queued in Windows'&&transferLabel({kind:'Bluetooth',model:'M221'})==='Transferred over Bluetooth','Transfer reports match the transport');
  await printerDialog();
  const detected=devices.filter(x=>x.model==='M220');
  if(detected.length){
    el('device').value=String(devices.indexOf(detected[0]));el('device').onchange();
    check(!el('probe').disabled,'Connection check enabled after destination selection');
    check(picked==='M220'&&pickTarget().model===picked,'Detected an installed M220 and selected its matching profile');
  }
  await capture('printer',[990,675]);close();leave();
  click('updates');
  check(!!el('updatePane')&&/^\d+\.\d+\.\d+$/.test(updater.version),'App updates shows installed version');
  const previousEnabled=enabled('check');
  el('updates-check').click();
  check(enabled('check')!==previousEnabled&&el('updates-download').disabled===previousEnabled,'Daily update preference persists and controls automatic downloads');
  el('updates-check').click();click('news');await capture('news');
  check(el('newsPane').textContent.includes('Clear film previews'),'Clear film release notes');
  check(!!el('newsPane')&&!el('updatePane'),'What’s new reopens from Updates');click('close');
  check(localStorage.getItem('updates.seen')===updater.version,'Update notes acknowledged');
  Object.assign(updater,{phase:'downloading',item:{version:'1.14.2',size:51525678,unmetered:true},percent:56});
  click('updates');check(el('upBar').value===56,'Background download progress');
  click('close');check(!dialog.open&&updater.phase==='downloading','Later keeps background download running');
  updater.phase='ready';click('updates');await capture('update-ready');
  check(!!$('[data-act="installUpdate"]')&&!el('upBar'),'Verified update offers restart');
  click('close');fa=night=true;home();click('updates');await capture('update-fa',[950,660]);
  check(dialog.scrollWidth<=dialog.clientWidth&&$('[data-act="installUpdate"]').textContent.includes('نصب'),'Persian update actions fit');
  click('close');Object.assign(updater,{phase:'idle',item:null});fa=night=false;home();
  fa=night=true;home('Templates','Electronics');await capture('fa-small');click('night');if(themeTransition){await themeTransition.ready;await capture('fa-wave',undefined,98);await themeTransition.finished;}check(!night&&fa,'Mirrored light mode switch');click('night');if(themeTransition)await themeTransition.finished;
  await editDocument(clone(catalog.templates[50]));select(5);fire('value','مقاومت ۱۰ کیلو');await capture('fa-editor');
  check($('[data-act="place:left"]').getBoundingClientRect().left<$('[data-act="place:right"]').getBoundingClientRect().left&&el('inspect').scrollWidth<=el('inspect').clientWidth,'Farsi alignment controls use physical directions and fit');
  click('place:middle');click('undo');
  symbolDialog('symbol');await capture('symbols');fire('symbolSearch','resistor');await pause(390);check(!!$('#symbols button')&&!$('.departing'),'Symbol search animation settles');close();sizeDialog(false);click('stock:1');await applySize();
  check(doc[9]===1,'Paper selection');await capture('rainbow');
  leave();current='M220';fa=night=false;home();
  for(const dark of [false,true]){
    const theme=dark?'dark':'light';
    night=dark;home();
    await editDocument(clone(catalog.templates[0]));
    const pixels=()=>proof(doc,profile(),prefsPrint);
    const before=pixels();
    sizeDialog(false);click('stock:3');await applySize();
    const after=pixels();
    check(!!$('#sheet.gel:not(.gelRound)')&&after.paper.toDataURL()===before.paper.toDataURL()&&
      after.job.bits===before.job.bits,'Clear rectangular film leaves PNG and thermal dots unchanged, '+theme);
    await capture('gel-'+theme+'-rect',[1160,810],700);
    sizeDialog(false);click('type:round');click('preset:20-20');await applySize();
    check(!!$('#sheet.gelRound')&&getComputedStyle(el('sheet'),'::before').backgroundImage.includes('clear-round.svg'),'Clear circle highlights, '+theme);
    const miniature=makeCanvas(1,1);
    drawMiniature(miniature,doc);
    check(miniature.classList.contains('gelRound')&&miniature.width===160,'Clear film miniature, '+theme);
    await capture('gel-'+theme+'-round',[1160,810],650);
    click('in');click('in');
    check(el('canvas').width>=el('sheet').clientWidth,'Clear editor respects display zoom, '+theme);
    click('fit');
    const round=pixels();
    printDialog();
    check(!!$('.proofFrame.gelRound')&&presentProof.job.bits===round.job.bits,'Clear round proof, '+theme);
    if(dark)await capture('gel-proof');
    close();sizeDialog(false);click('stock:0');await applySize();
    check(!$('#sheet.gel')&&!$('#sheet.gelRound')&&pixels().job.bits===round.job.bits,'Changing stock clears film only, '+theme);
    leave();
  }
  fa=true;night=false;home();
  showNews();
  check(el('newsPane').textContent.includes('پیش‌نمایش برچسب شفاف'),'Persian clear film release notes');
  await capture('news-fa');close();
  await editDocument(clone(catalog.templates[0]));
  sizeDialog(false);click('stock:3');await applySize();
  await capture('gel-light-rect-fa',[1160,810],660);
  leave();fa=false;home();
  click('new');click('preset:50-25');await applySize();addKind('text','Sample');check(doc[2]===25&&layer()[1]==='Sample','Blank design');
  leave();home();await capture('small');
  const photo=clone(catalog.templates[2]);
  await loadPictures(photo);
  const imageProof=proof(photo,profile(),prefsPrint,['',50,50,false]);
  const [imagePacket]=await host('testJob',{model:'M220',match:'M220',jobs:[imageProof.job],imageTest:true});
  check(imagePacket.bytes===20016&&imageProof.job.width===400&&imageProof.job.height===400,'Nidec image framed on 50 by 50 mm stock');
  await host('png',{sample:'image-proof',data:imageProof.paper.toDataURL('image/png').split(',')[1]});
  let invalid=[],codes=0;
  for(const id of ['M220','M02S']){
    const m=models.find(x=>x.id===id);
    for(const [index,d] of catalog.templates.entries()){
      if(d[1]>m.max||!d[4].some(a=>['qr','barcode'].includes(a[0])))continue;
      const p=proof(d,m,prefsPrint);
      await host('png',{sample:id+'-'+index,data:p.paper.toDataURL('image/png').split(',')[1]});codes++;
    }
  }
  check(codes===42,'Rendered 42 machine-readable code fixtures');
  const fails=fn=>{try{fn();}catch{return true;}return false;};
  check(fails(()=>jobsFor(batchRows(catalog.templates[52],5,'A01,ABCDEFGHIJKLMNOPQRSTUVWXYZABCDEFGHIJKLMNOPQRSTUVWXYZ',true))),'Later invalid barcode prevented batch');
  check(fails(()=>batchRows(catalog.templates[50],5,'x,'.repeat(101),true)),'Overlong batch blocked');
  check(fails(()=>proof(['Blank',50,30,false,[]],profile(),prefsPrint)),'No blank jobs');
  let hundred=batchRows(catalog.templates[50],5,Array.from({length:100},(_,i)=>i+' kΩ').join(','),true);
  check(jobsFor(hundred).length===100&&hundred[99][4][1][1]==='A100','100-value preflight');
  check(catalog.symbols.every(key=>catalog.parts[key]?.length),'All reusable symbols have vector data');
  for(const [i,d] of catalog.templates.entries()){
    try{
      await loadPictures(d);proof(d,profile(),prefsPrint);
    }catch(e){invalid.push(d[0]+': '+e.message);}
  }
  check(!invalid.length,'All built-in designs render. '+invalid.join(', '));
  await editDocument(clone(catalog.templates[3]));await capture('wifi',[1280,828]);leave();
  await editDocument(clone(catalog.templates[0]));await capture('barcode');leave();
  check(true,'Native endpoint structure, band parsing, blank rejection, preflight and PNG export');
    current='M220';fa=night=false;home();await pause(50);
  await capture('workbench-home',[1250,830]);
  workshop();await capture('workbench-generator');
  check(resistorValues(12,1000,10000).join(',')==='1 kΩ,1.2 kΩ,1.5 kΩ,1.8 kΩ,2.2 kΩ,2.7 kΩ,3.3 kΩ,3.9 kΩ,4.7 kΩ,5.6 kΩ,6.8 kΩ,8.2 kΩ,10 kΩ','E12 exact list');
  for(const n of [24,48,96,192])check(resistorValues(n,100,999).length===n,'E'+n+' decade');
  await generate('0');check(rows.length===13&&rows[12][4][1][1]==='A13','Resistor generator to print preview');
  const run=runDetails();await rememberRun(2,{...run,values:'1 kΩ\n1.2 kΩ'});close();leave();
  await showHistory();await reprint(0);check(rows.length===2&&rows[1][4][5][1]==='1.2 kΩ','History opens a batch for reprint');
  close();leave();workshop(1);el('url').value='https://example.com/555';await generate('1');
  check(doc[4].at(-1)[0]==='qr'&&!!proof(doc,profile(),prefsPrint).job.bits,'IC with datasheet QR proof');leave();
  workshop(2);await generate('2');check(doc[4].some(a=>a[1].includes('mAh')),'Battery label');
  await saveDraft();const draft=await vault('get','draft');check(draft.doc[0]===doc[0],'Recoverable draft after creation');
  watch.disconnect();home();await recover();check(dirty&&doc[0]===draft.doc[0],'Restore draft as unsaved');
  select(0);actions.lock();const n=doc[4].length;actions.delete();check(doc[4].length===n,'Locked layer survives delete');
  actions.lock();const before=proof(doc,profile(),prefsPrint).job.bits;actions.hide();
  check(proof(doc,profile(),prefsPrint).job.bits!==before,'Hidden layer omitted from print');actions.hide();
  const space=[0,5,50].map(x=>makeLayer('text','X',x,0,4,10));
  check(spaced(space,2)[1][1]===25&&guideSnap(space[1],space,2,100,3).start===4,'Snap and distribution');
  close();leave();await editDocument(['Workshop',50,50,true,[],'Mine',1,'',false,1]);
  addKind('text','Spool   •   کارگاه   123');optionsDialog();fire('o2','2');fire('o4','2');actions.commitStyle();
  check(typeset('1',fx(layer()))==='۱'&&!!proof(doc,profile(),prefsPrint).job.bits,'Mixed script arc and Persian digits');
  newTool('border');actions.commitStyle();el('toast').textContent='';await capture('workbench-curve');
  const data=projectText([doc],'project');const copy=parseProjects(data)[3][0];
  const android=parseProjects("[\"Spool\",1,\"project\",[[\"Workshop\",50,50,true,[[\"text\",\"Spool   •   کارگاه   123\",0,0,400,400,0,false,false,1,false,0,false,0,[0,0,2,0,2,3,3,3,0,0,0,100,100,\"\",0,0,0,0,180]],[\"border\",\"Double\",6,6,388,388,0,false,false,1,false,0,false,0,[0,0,0,0,0,3,3,3,1,0,0,100,100,\"\",0,0,0,0,180]]],\"Mine\",0,\"\",false,1]]]")[3][0];
  check(proof(android,profile(),prefsPrint).job.bits===proof(doc,profile(),prefsPrint).job.bits,'Windows to Android to Windows preserves layers and monochrome proof');
  check(proof(copy,profile(),prefsPrint).job.bits===proof(doc,profile(),prefsPrint).job.bits,'Portable project keeps the dots');
  await saveProject(false);await restoreLibrary([copy]);check(library.some(r=>r.doc[0]==='Workshop'),'Restore library adds copies');
  let rejected=false;const malformed=clone(copy);malformed[4][0][14][6]=10000;
  try{parseProjects(JSON.stringify(['Spool',1,'project',[malformed]]));}catch{rejected=true;}check(rejected,'Refuse invalid layer options');
  await editDocument(['Drawing',50,50,false,[],'Mine',1,'',false,0]);
  for(const kind of ['arrow','dimension','table']){newTool(kind);if(dialog.open)actions.commitStyle();check(proof(doc,profile(),prefsPrint).job.bits.length,kind+' proof');}
  insertTool(makeLayer('ink','[[[0,0],[400,500],[900,300]]]',10,10,120,100));check(!!proof(doc,profile(),prefsPrint).job.bits,'Freehand proof');
  addKind('picture','nidec');optionsDialog();fire('o14',2);fire('o8',1);fire('o9',10);fire('o17',50);actions.commitStyle();
  check(fx(layer())[11]===90&&!!proof(doc,profile(),prefsPrint).job.bits,'Crop, mask and thermal photo proof');
  await capture('workbench-tools');printDialog();calibrate();el('calX').value='1';applyCal();check(calibration(profile(),doc).x===8,'Calibration uses physical millimeters');close();
  localStorage.removeItem(calKey(profile(),doc));
  const fontData=await (await fetch('content/fonts/'+catalog.fonts[0].file)).arrayBuffer();
  addKind('text','Custom face');await addFont(new File([fontData],'MyFont.ttf'));check(customFaces.has(fx(layer())[13])&&!!proof(doc,profile(),prefsPrint).job.bits,'Import a font and print');
  leave();await pause(300);check(!(await vault('get','draft')),'Leaving without changes clears the draft');
  fa=true;home();workshop(2);await capture('workbench-fa',[960,675]);close();fa=false;home();
  await host('done',{ok:true,report:logs.join('\n')});
 }catch(e){await host('done',{ok:false,report:logs.join('\n')+'\n'+(e.stack||String(e))});}
}
