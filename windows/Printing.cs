using System.ComponentModel;
using System.Drawing.Printing;
using System.Net;
using System.Net.Sockets;
using System.Runtime.InteropServices;
using System.Text.Json;
using System.Text.RegularExpressions;

namespace Spool;

record Target(string Id, string Name, string Kind, string Model, ulong Address=0);
record Profile(string Id, int Max, int Dots, int Dpi, bool Continuous)
{
    internal static readonly Profile[] Models = [
        new("M220",75,576,203,false), new("M221",75,576,203,false),
        new("M110",50,384,203,false), new("M120",50,384,203,false),
        new("M02",53,384,203,true), new("M02S",53,576,300,true), new("TP-P300",80,576,203,true)
    ];
    internal bool Full => Continuous || Id=="M221";
    internal int Pixels(int mm) => Dpi==300 ? (int)Math.Round(mm*300/25.4) : mm*8;
    internal static string Detect(string name)
    {
        name=name.Trim().ToUpperInvariant();
        if(name.StartsWith("Q198"))return "M220";
        if(Regex.IsMatch(name,@"\bTP[-_ ]*P300\b"))return "TP-P300";
        if(Regex.IsMatch(name,@"M02[-_ ]*(PRO|PLUS|X|S[-_ ]*PRO)"))return "unsupported";
        foreach(var p in Models)
            if(Regex.IsMatch(name,@"(^|[ ._-])"+p.Id+@"($|[ ._-])"))return p.Id;
        return Regex.IsMatch(name,@"(PHOMEMO|MEVA|MR[.]?IN)[ _-]*(M\d+|D\d+|TP[-_ ])")?"unsupported":"";
    }
    // Browser passes only black/white dots. No printer-language commands cross the UI bridge.
    internal byte[] Frame(int width,int height,byte[] bits)
    {
        if(width<160 || width>Dots || width%8!=0 || (Full && width!=Dots)
            || height<Pixels(10) || height>Pixels(150) || bits.Length!=width/8*height
            || !bits.Any(b=>b!=0))throw new InvalidDataException("Check paper size and artwork.");
        using var job=new MemoryStream();
        if(!Continuous && Id!="M220")
            job.Write([27,78,13,5,27,78,4,(byte)(Id=="M221"?10:8),31,17,10]);
        bool pocket=Id is "M02" or "M02S";
        if(pocket)job.Write([27,64,27,97,1]);
        int stride=width/8, block=pocket?255:Continuous?48:height;
        for(int y=0;y<height;y+=block){
            int rows=Math.Min(block,height-y);
            job.Write([29,118,48,0,(byte)stride,0,(byte)rows,(byte)(rows>>8)]);
            job.Write(bits,y*stride,rows*stride);
        }
        if(pocket)job.Write([27,100,2]);
        else if(!Continuous)job.Write([31,240,5,0,31,240,3,0]);
        return job.ToArray();
    }
    internal List<byte[]> Prepare(string target,JsonElement rows)
    {
        if(target!="" && target!=Id) throw new InvalidOperationException("The selected printer does not match this model.");
        if(rows.GetArrayLength() is <1 or >100)throw new InvalidDataException("Select 1–100 labels.");
        var jobs=new List<byte[]>();
        foreach(var item in rows.EnumerateArray())
            jobs.Add(Frame(item.GetProperty("width").GetInt32(),item.GetProperty("height").GetInt32(),
                           item.GetProperty("bits").GetBytesFromBase64()));
        return jobs;
    }
}

static class Printing
{
    // bthprops.cpl returns only paired devices. Never start discovery or pair silently.
    [StructLayout(LayoutKind.Sequential)]
    struct Search {
        public int size,authenticated,remembered,unknown,connected,inquiry;
        public byte timeout;
        public IntPtr radio;
    }
    [StructLayout(LayoutKind.Sequential,CharSet=CharSet.Unicode)]
    struct Device {
        public int size;
        public ulong address;
        public int type,connected,remembered,authenticated;
        public long seenA,seenB,usedA,usedB;
        [MarshalAs(UnmanagedType.ByValTStr,SizeConst=248)] public string name;
    }
    [DllImport("bthprops.cpl", SetLastError=true)] static extern IntPtr BluetoothFindFirstDevice(ref Search search,ref Device info);
    [DllImport("bthprops.cpl")] static extern bool BluetoothFindNextDevice(IntPtr find,ref Device info);
    [DllImport("bthprops.cpl")] static extern bool BluetoothFindDeviceClose(IntPtr find);
    internal static List<Target> List()
    {
        List<Target> list=[];
        try {
            var search=new Search{size=Marshal.SizeOf<Search>(),authenticated=1,remembered=1};
            var device=new Device{size=Marshal.SizeOf<Device>()};
            IntPtr find=BluetoothFindFirstDevice(ref search,ref device);
            if(find!=IntPtr.Zero){
                try{
                    do{
                        string name=device.name?.Trim()??"";
                        if(name!="" && (device.authenticated!=0 || device.remembered!=0)){
                            string id=$"bt-{device.address:X12}";
                            if(!list.Any(d=>d.Id==id))list.Add(new(id,name,"Bluetooth",Profile.Detect(name),device.address));
                        }
                    }while(BluetoothFindNextDevice(find,ref device));
                } finally {BluetoothFindDeviceClose(find);}
            }
        } catch(DllNotFoundException) { }
        try {
            foreach(string name in PrinterSettings.InstalledPrinters){
                if(Regex.IsMatch(name,"PDF|OneNote|XPS|Fax|File:|Document Writer",RegexOptions.IgnoreCase))continue;
                list.Add(new("raw-"+name,name,"Windows RAW",Profile.Detect(name)));
            }
        } catch(Win32Exception) { }
        return list.OrderBy(t=>t.Model=="").ThenBy(t=>t.Name).ToList();
    }

    sealed class SerialEndpoint(ulong address):EndPoint {
        public override AddressFamily AddressFamily=>(AddressFamily)32;
        // SOCKADDR_BTH in ws2bth.h is packed. Port 0 resolves SPP by service UUID.
        public override SocketAddress Serialize(){
            var remote=new SocketAddress(AddressFamily,30);
            var fields=BitConverter.GetBytes(address).Concat(new Guid("00001101-0000-1000-8000-00805f9b34fb").ToByteArray()).ToArray();
            for(int i=0;i<fields.Length;i++)remote[2+i]=fields[i];
            return remote;
        }
        public override EndPoint Create(SocketAddress address)=>this;
    }
    static Socket Connect(Target destination,CancellationToken cancel)
    {
        var socket=new Socket((AddressFamily)32,SocketType.Stream,(ProtocolType)3);
        try{
            socket.SendTimeout=20000;
            using var timeout=CancellationTokenSource.CreateLinkedTokenSource(cancel);
            timeout.CancelAfter(TimeSpan.FromSeconds(18));
            using var abort=timeout.Token.Register(socket.Dispose);
            socket.Connect(new SerialEndpoint(destination.Address));
            return socket;
        }catch{socket.Dispose();throw;}
    }

    static void WriteAll(Socket socket,ReadOnlySpan<byte> data)
    {
        while(!data.IsEmpty){
            int count=socket.Send(data[..Math.Min(256,data.Length)],SocketFlags.None);
            if(count<=0)throw new IOException("Bluetooth disconnected.");
            data=data[count..];
            if(!data.IsEmpty)Thread.Sleep(16);
        }
    }

    // Same non-printing query and streamed reply as the Android M220 driver.
    // The response confirms communication, not that paper left the printer.
    internal sealed class ModeReader
    {
        int prior=-1,last=-1;
        public int Push(byte value){
            int result=prior==26 && last==12 ? value : -1;
            prior=last;last=value;
            return result;
        }
    }
    static int ReadMode(Socket socket,bool afterLabel)
    {
        var parser=new ModeReader();
        var bytes=new byte[512];
        for(int attempt=0;attempt<2;attempt++){
            WriteAll(socket,[31,17,25]);
            var clock=System.Diagnostics.Stopwatch.StartNew();
            int timeout=afterLabel?4000:1800;
            while(clock.ElapsedMilliseconds<timeout){
                if(!socket.Poll(100_000,SelectMode.SelectRead))continue;
                int n=socket.Receive(bytes);
                if(n<=0)throw new IOException("Bluetooth disconnected.");
                for(int i=0;i<n;i++){
                    int mode=parser.Push(bytes[i]);
                    if(mode>=0)return mode;
                }
            }
        }
        throw new IOException(afterLabel?
            "No reply after transfer. Check the paper before retrying.":
            "M220 did not reply. Close other printer apps and reconnect.");
    }
    internal static string Check(Target destination,CancellationToken cancel)
    {
        if(destination.Kind!="Bluetooth"){
            CheckQueue(destination.Name);
            return "Windows queue available";
        }
        using var socket=Connect(destination,cancel);
        if(destination.Model!="M220")return "Bluetooth connected";
        return ReadMode(socket,false) switch {
            10=>"M220 replied · Gap",11=>"M220 replied · Continuous",_=>"M220 replied"
        };
    }

    internal static void Send(Target destination,List<byte[]> jobs,Action<int> progress,CancellationToken cancel)
    {
        using Socket? socket=destination.Kind=="Bluetooth"?Connect(destination,cancel):null;
        bool m220=socket!=null && destination.Model=="M220";
        if(m220)ReadMode(socket!,false);
        for(int i=0;i<jobs.Count;i++){
            cancel.ThrowIfCancellationRequested();
            byte[] data=jobs[i];
            if(socket!=null){
                WriteAll(socket,data);
                // Closing RFCOMM as soon as Send returns may discard pending bytes.
                // Keep it open through the printer's processing window. Never
                // resend a raster on a timeout, even if the status query is retried.
                Thread.Sleep(m220?1250:900);
                if(m220)ReadMode(socket,true);
            }else SpoolRaw(destination.Name,data);
            progress(i+1);
            if(i+1<jobs.Count && cancel.WaitHandle.WaitOne(m220?250:1200))break;
        }
    }

    [StructLayout(LayoutKind.Sequential)]
    struct PrinterInfo {
        public IntPtr server,name,share,port,driver,comment,location,mode,separator,processor,type,parameters,security;
        public uint attributes,priority,defaultPriority,start,until,status,jobs,average;
    }
    [DllImport("winspool.drv",CharSet=CharSet.Unicode,SetLastError=true)]
    static extern bool GetPrinter(IntPtr printer,int level,IntPtr data,int size,out int needed);
    static bool Blocked(uint attributes,uint status)=>
        (attributes & 0x400)!=0 || (status & (1|2|4|8|16|64|128|4096|1048576|4194304))!=0;
    internal static void CheckQueue(string name){
        if(!OpenPrinter(name,out var p,IntPtr.Zero))throw new Win32Exception();
        try{CheckQueue(p);}finally{ClosePrinter(p);}
    }
    static void CheckQueue(IntPtr p){
        GetPrinter(p,2,IntPtr.Zero,0,out int size);
        if(size<Marshal.SizeOf<PrinterInfo>())throw new Win32Exception();
        var data=Marshal.AllocHGlobal(size);
        try{
            if(!GetPrinter(p,2,data,size,out _))throw new Win32Exception();
            var info=Marshal.PtrToStructure<PrinterInfo>(data);
            if(Blocked(info.attributes,info.status))
                throw new IOException("Windows queue offline or blocked. Check USB or select Bluetooth.");
        }finally{Marshal.FreeHGlobal(data);}
    }

    [StructLayout(LayoutKind.Sequential,CharSet=CharSet.Unicode)]
    struct Document {public string Name; public string? File; public string Type;}
    [DllImport("winspool.drv",CharSet=CharSet.Unicode,SetLastError=true)] static extern bool OpenPrinter(string name,out IntPtr printer,IntPtr options);
    [DllImport("winspool.drv",CharSet=CharSet.Unicode,SetLastError=true)] static extern int StartDocPrinter(IntPtr printer,int level,ref Document doc);
    [DllImport("winspool.drv",SetLastError=true)] static extern bool StartPagePrinter(IntPtr printer);
    [DllImport("winspool.drv",SetLastError=true)] static extern bool WritePrinter(IntPtr printer,byte[] data,int length,out int written);
    [DllImport("winspool.drv",SetLastError=true)] static extern bool EndPagePrinter(IntPtr printer);
    [DllImport("winspool.drv",SetLastError=true)] static extern bool EndDocPrinter(IntPtr printer);
    [DllImport("winspool.drv")] static extern bool AbortPrinter(IntPtr printer);
    [DllImport("winspool.drv")] static extern bool ClosePrinter(IntPtr printer);
    static void SpoolRaw(string name,byte[] data){
        if(!OpenPrinter(name,out var p,IntPtr.Zero))throw new Win32Exception();
        try {
            CheckQueue(p);
            var doc=new Document{Name="Spool label",Type="RAW"};
            if(StartDocPrinter(p,1,ref doc)==0)throw new Win32Exception();
            try{
                if(!StartPagePrinter(p)||!WritePrinter(p,data,data.Length,out int written)
                    ||written!=data.Length||!EndPagePrinter(p)||!EndDocPrinter(p))throw new Win32Exception();
            }catch{AbortPrinter(p); throw;}
        }finally{ClosePrinter(p);}
    }

    internal static void Verify(){
        if(Marshal.SizeOf<Device>()!=560 || Marshal.SizeOf<Search>()!=40)throw new Exception("Bluetooth structure layout");
        var reader=new ModeReader();
        foreach(byte b in new byte[]{12,10,26,26,12})
            if(reader.Push(b)!=-1)throw new Exception("Premature status match");
        if(reader.Push(10)!=10||reader.Push(26)!=-1||reader.Push(12)!=-1||reader.Push(11)!=11)
            throw new Exception("Split M220 mode response");
        if(!Blocked(1024,0)||!Blocked(0,128)||!Blocked(0,16)||Blocked(0,1024))
            throw new Exception("Windows queue readiness");
        var endpoint=new SerialEndpoint(0x102030405060).Serialize();
        if(endpoint.Size!=30||endpoint[2]!=0x60||endpoint[7]!=0x10||endpoint[10]!=1||endpoint[11]!=17||endpoint[26]!=0)
            throw new Exception("SPP address");
        if(Profile.Detect("Q198-device")!="M220" || Profile.Detect("M02 Pro")!="unsupported"
           || Profile.Detect("Mr.in_M02S")!="M02S")throw new Exception("Bluetooth matching");
        foreach(var p in Profile.Models){
            int rows=p.Pixels(150),bytes=p.Dots/8;
            var raw=Enumerable.Range(0,rows*bytes).Select(i=>(byte)(i*13)).ToArray();
            var job=p.Frame(p.Dots,rows,raw);
            int offset=p.Id switch {"M220" or "TP-P300"=>0,"M02" or "M02S"=>5,_=>11};
            if(p.Id is "M02" or "M02S" && !job.AsSpan(0,5).SequenceEqual(new byte[]{27,64,27,97,1}))throw new Exception("Pocket initialization");
            int y=0;
            while(y<rows){
                int height=job[offset+6]+job[offset+7]*256;
                if(job[offset]!=29||job[offset+1]!=118||job[offset+2]!=48||job[offset+4]!=bytes||
                    height<1 || height>(p.Continuous?(p.Id=="TP-P300"?48:255):rows) ||
                    !job.AsSpan(offset+8,height*bytes).SequenceEqual(raw.AsSpan(y*bytes,height*bytes)))
                    throw new Exception("Invalid band "+p.Id);
                y+=height;offset+=8+height*bytes;
            }
            byte[] trailer=p.Continuous?(p.Id=="TP-P300"?[]:[27,100,2]):[31,240,5,0,31,240,3,0];
            if(!job.AsSpan(offset).SequenceEqual(trailer))throw new Exception("Invalid trailer");
            try{p.Frame(p.Dots,rows,new byte[raw.Length]);throw new Exception("Blank accepted");}catch(InvalidDataException){}
        }
    }
}
