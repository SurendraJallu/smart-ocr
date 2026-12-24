import 'dart:convert';
import 'dart:io';
import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:http/http.dart' as http;
import 'package:image_picker/image_picker.dart';
import 'package:shared_preferences/shared_preferences.dart';

const apiBaseUrl = String.fromEnvironment('API_BASE_URL', defaultValue: 'http://10.0.2.2:8081');

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();
  final themes = ThemeController();
  await themes.load();
  runApp(SmartOcrApp(themes: themes));
}

class ThemeController extends ChangeNotifier {
  ThemeMode mode = ThemeMode.system;
  Future<void> load() async {
    final p = await SharedPreferences.getInstance();
    mode = ThemeMode.values.firstWhere((e) => e.name == p.getString('theme'),
        orElse: () => ThemeMode.system);
  }
  Future<void> set(ThemeMode value) async {
    mode = value; notifyListeners();
    final p = await SharedPreferences.getInstance();
    await p.setString('theme', value.name);
  }
}

class SmartOcrApp extends StatelessWidget {
  const SmartOcrApp({required this.themes, super.key});
  final ThemeController themes;
  ThemeData buildTheme(Brightness b) {
    final c = ColorScheme.fromSeed(seedColor: const Color(0xFF1769E0), brightness: b);
    return ThemeData(useMaterial3: true, colorScheme: c,
      scaffoldBackgroundColor: b == Brightness.light ? const Color(0xFFF5F7FC) : const Color(0xFF101827),
      cardTheme: CardThemeData(elevation: 0, color: c.surface,
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(20))));
  }
  @override
  Widget build(BuildContext context) => AnimatedBuilder(animation: themes, builder: (_, __) =>
    MaterialApp(title: 'Smart OCR', debugShowCheckedModeBanner: false,
      themeMode: themes.mode, theme: buildTheme(Brightness.light),
      darkTheme: buildTheme(Brightness.dark), home: Shell(themes: themes)));
}

class Api {
  Uri url(String path, [Map<String,String>? query]) {
    final b = Uri.parse(apiBaseUrl);
    return b.replace(path: b.path.replaceFirst(RegExp(r'/$'), '') + path, queryParameters: query);
  }
  Future<Map<String,dynamic>> decode(http.Response r) async {
    dynamic body;
    try { body = jsonDecode(r.body); } on FormatException { throw Exception('Invalid server response'); }
    if (r.statusCode < 200 || r.statusCode > 299) {
      final m = body is Map ? (body['message'] ?? body['detail'] ?? body['error']) : null;
      throw Exception(m?.toString() ?? 'HTTP ' + r.statusCode.toString());
    }
    if (body is! Map<String,dynamic>) throw Exception('Unexpected response format');
    return body;
  }
  Future<Map<String,dynamic>> recognize(XFile f) async {
    final q = http.MultipartRequest('POST', url('/api/v1/ocr/recognize'))
      ..files.add(await http.MultipartFile.fromPath('image', f.path));
    return decode(await http.Response.fromStream(await q.send().timeout(const Duration(minutes:3))));
  }
  Future<Map<String,dynamic>> history() async =>
    decode(await http.get(url('/api/v1/ocr', {'page':'0','size':'50'})));
  Future<Map<String,dynamic>> detail(String id) async => decode(await http.get(url('/api/v1/ocr/' + id)));
}

class Shell extends StatefulWidget {
  const Shell({required this.themes, super.key});
  final ThemeController themes;
  @override State<Shell> createState() => _ShellState();
}
class _ShellState extends State<Shell> {
  int tab = 0; final api = Api();
  @override Widget build(BuildContext context) => Scaffold(
    body: IndexedStack(index: tab, children: [
      Home(api: api, history: () => setState(() => tab = 1)),
      History(api: api), Settings(themes: widget.themes)]),
    bottomNavigationBar: NavigationBar(selectedIndex: tab,
      onDestinationSelected: (v) => setState(() => tab = v),
      destinations: const [
        NavigationDestination(icon: Icon(Icons.home_outlined), selectedIcon: Icon(Icons.home), label: 'Home'),
        NavigationDestination(icon: Icon(Icons.history), label: 'History'),
        NavigationDestination(icon: Icon(Icons.tune), label: 'Settings')]));
}

class Home extends StatelessWidget {
  Home({required this.api, required this.history, super.key});
  final Api api; final VoidCallback history; final picker = ImagePicker();
  Future<void> choose(BuildContext c, ImageSource source) async {
    try {
      final f = await picker.pickImage(source: source, imageQuality: 95, maxWidth: 2400);
      if (f == null || !c.mounted) return;
      await Navigator.push(c, MaterialPageRoute<void>(builder: (_) => Preview(file: f, api: api)));
    } on PlatformException {
      if (c.mounted) ScaffoldMessenger.of(c).showSnackBar(const SnackBar(content: Text('Camera or photo access unavailable.')));
    }
  }
  @override Widget build(BuildContext context) {
    final t = Theme.of(context);
    return SafeArea(child: ListView(padding: const EdgeInsets.all(20), children: [
      Row(children: [
        Container(width:48,height:48,decoration:BoxDecoration(color:t.colorScheme.primary,borderRadius:BorderRadius.circular(15)),
          child: const Icon(Icons.document_scanner,color:Colors.white,size:28)),
        const SizedBox(width:12), const Expanded(child: Column(crossAxisAlignment:CrossAxisAlignment.start,
          children:[Text('Smart OCR',style:TextStyle(fontSize:22,fontWeight:FontWeight.w800)),Text('Scan. Recognize. Organize.')])),
        IconButton(onPressed:()=>showAboutDialog(context:context,applicationName:'Smart OCR',applicationVersion:'1.0.0'),icon:const Icon(Icons.info_outline))
      ]),
      const SizedBox(height:24),
      Container(padding:const EdgeInsets.all(22),decoration:BoxDecoration(borderRadius:BorderRadius.circular(26),
        gradient:const LinearGradient(colors:[Color(0xFF1769E0),Color(0xFF0745B8)],begin:Alignment.topLeft,end:Alignment.bottomRight)),
        child:Column(crossAxisAlignment:CrossAxisAlignment.start,children:[
          const Text('Your documents,\\nready to be understood.',style:TextStyle(color:Colors.white,fontSize:24,height:1.2,fontWeight:FontWeight.w800)),
          const SizedBox(height:10),Text('Turn pages and photos into searchable text.',style:TextStyle(color:Colors.white.withOpacity(.9))),
          const SizedBox(height:22),Row(children:[
            Expanded(child:FilledButton.icon(style:FilledButton.styleFrom(backgroundColor:Colors.white,foregroundColor:const Color(0xFF104FBF),padding:const EdgeInsets.symmetric(vertical:15)),
              onPressed:()=>choose(context,ImageSource.camera),icon:const Icon(Icons.camera_alt),label:const Text('Scan document'))),
            const SizedBox(width:10),IconButton.filledTonal(tooltip:'Choose from gallery',
              style:IconButton.styleFrom(backgroundColor:Colors.white24,foregroundColor:Colors.white,padding:const EdgeInsets.all(15)),
              onPressed:()=>choose(context,ImageSource.gallery),icon:const Icon(Icons.photo_library))
          ])
        ])),
      const SizedBox(height:24),Row(children:[Text('Quick actions',style:t.textTheme.titleMedium?.copyWith(fontWeight:FontWeight.w800)),
        const Spacer(),TextButton(onPressed:history,child:const Text('View history'))]),
      Row(children:const [
        _Quick(icon:Icons.history,label:'History',color:Color(0xFF0E9F6E)),SizedBox(width:9),
        _Quick(icon:Icons.bolt,label:'Fast OCR',color:Color(0xFFDB8B18)),SizedBox(width:9),
        _Quick(icon:Icons.shield_outlined,label:'Privacy',color:Color(0xFF3978D8))]),
      const SizedBox(height:24),Text('A simpler way to work with documents',style:t.textTheme.titleMedium?.copyWith(fontWeight:FontWeight.w800)),
      const _Feature(icon:Icons.document_scanner_outlined,title:'Capture or choose',subtitle:'Use your camera or select an image.'),
      const _Feature(icon:Icons.text_snippet_outlined,title:'Extract text',subtitle:'Recognize text with your selected OCR engine.'),
      const _Feature(icon:Icons.manage_search,title:'Find it later',subtitle:'Revisit previous results in your history.')
    ]));
  }
}
class _Quick extends StatelessWidget {
  const _Quick({required this.icon,required this.label,required this.color});
  final IconData icon; final String label; final Color color;
  @override Widget build(BuildContext c)=>Expanded(child:Card(child:Padding(padding:const EdgeInsets.symmetric(vertical:15),
    child:Column(children:[Icon(icon,color:color),const SizedBox(height:7),Text(label)]))));
}
class _Feature extends StatelessWidget {
  const _Feature({required this.icon,required this.title,required this.subtitle});
  final IconData icon; final String title,subtitle;
  @override Widget build(BuildContext c)=>Card(child:ListTile(leading:CircleAvatar(child:Icon(icon)),title:Text(title),subtitle:Text(subtitle)));
}

class Preview extends StatefulWidget {
  const Preview({required this.file,required this.api,super.key});
  final XFile file; final Api api;
  @override State<Preview> createState()=>_PreviewState();
}
class _PreviewState extends State<Preview> {
  bool busy=false;
  Future<void> run() async {
    setState(()=>busy=true);
    try {
      final r=await widget.api.recognize(widget.file);
      if(!mounted)return;
      await Navigator.pushReplacement(context,MaterialPageRoute<void>(builder:(_)=>Result(
        text:r['text']?.toString()??'',engine:r['engine']?.toString()??'Unknown',
        language:r['language']?.toString()??'Unknown',filename:widget.file.name)));
    } catch(e) {
      if(mounted)ScaffoldMessenger.of(context).showSnackBar(SnackBar(content:Text('OCR failed: '+e.toString())));
    } finally {if(mounted)setState(()=>busy=false);}
  }
  @override Widget build(BuildContext c)=>Scaffold(appBar:AppBar(title:const Text('Review image')),
    body:Padding(padding:const EdgeInsets.all(20),child:Column(children:[
      Expanded(child:ClipRRect(borderRadius:BorderRadius.circular(20),child:Image.file(File(widget.file.path),width:double.infinity,fit:BoxFit.contain))),
      Card(child:ListTile(leading:const Icon(Icons.image),title:Text(widget.file.name,maxLines:1,overflow:TextOverflow.ellipsis),subtitle:const Text('Check the image before recognition.'))),
      SizedBox(width:double.infinity,child:FilledButton.icon(onPressed:busy?null:run,
        icon:busy?const SizedBox(width:18,height:18,child:CircularProgressIndicator(strokeWidth:2)):const Icon(Icons.document_scanner),
        label:Text(busy?'Recognizing…':'Recognize text')))
    ])));
}
class Result extends StatelessWidget {
  const Result({required this.text,required this.engine,required this.language,required this.filename,super.key});
  final String text,engine,language,filename;
  @override Widget build(BuildContext c)=>Scaffold(appBar:AppBar(title:const Text('OCR results'),actions:[
    IconButton(icon:const Icon(Icons.copy),onPressed:text.isEmpty?null:()async{
      await Clipboard.setData(ClipboardData(text:text));
      if(c.mounted)ScaffoldMessenger.of(c).showSnackBar(const SnackBar(content:Text('Text copied.')));
    })]),
    body:ListView(padding:const EdgeInsets.all(20),children:[
      Card(color:Theme.of(c).colorScheme.primaryContainer,child:const ListTile(leading:Icon(Icons.check_circle),title:Text('Recognition completed'))),
      Card(child:ListTile(title:Text(filename),subtitle:Text(engine+' • '+language))),
      Text('Extracted text',style:Theme.of(c).textTheme.titleMedium),
      Card(child:Padding(padding:const EdgeInsets.all(18),child:SelectableText(text.isEmpty?'No text detected.':text)))
    ]));
}

class History extends StatefulWidget {
  const History({required this.api,super.key}); final Api api;
  @override State<History> createState()=>_HistoryState();
}
class _HistoryState extends State<History> {
  late Future<Map<String,dynamic>> future;
  @override void initState(){super.initState();future=widget.api.history();}
  Future<void> refresh()async{final f=widget.api.history();setState(()=>future=f);await f;}
  @override Widget build(BuildContext c)=>SafeArea(child:RefreshIndicator(onRefresh:refresh,
    child:CustomScrollView(physics:const AlwaysScrollableScrollPhysics(),slivers:[
      SliverAppBar(pinned:true,title:const Text('Document history'),actions:[IconButton(onPressed:refresh,icon:const Icon(Icons.refresh))]),
      SliverPadding(padding:const EdgeInsets.all(16),sliver:SliverToBoxAdapter(child:FutureBuilder<Map<String,dynamic>>(future:future,builder:(c,s){
        if(s.connectionState==ConnectionState.waiting)return const Padding(padding:EdgeInsets.all(40),child:Center(child:CircularProgressIndicator()));
        if(s.hasError)return Center(child:Text('Could not load history: '+s.error.toString()));
        final rows=(s.data?['content'] as List<dynamic>?)?.whereType<Map<String,dynamic>>().toList()??[];
        if(rows.isEmpty)return const Center(child:Padding(padding:EdgeInsets.all(40),child:Text('No scans yet. Your documents will appear here.')));
        return Column(children:rows.map((r){
          final id=r['id']?.toString()??'';
          return Card(child:ListTile(leading:const CircleAvatar(child:Icon(Icons.description_outlined)),
            title:Text(r['filename']?.toString()??'Document',maxLines:1,overflow:TextOverflow.ellipsis),
            subtitle:Text((r['engine']??'OCR').toString()+' • '+(r['language']??'').toString()),
            trailing:const Icon(Icons.chevron_right),onTap:id.isEmpty?null:()=>Navigator.push(c,MaterialPageRoute<void>(builder:(_)=>Detail(id:id,api:widget.api)))));
        }).toList());
      })))
    ])));
}
class Detail extends StatelessWidget {
  const Detail({required this.id,required this.api,super.key});final String id;final Api api;
  @override Widget build(BuildContext c)=>Scaffold(appBar:AppBar(title:const Text('Document details')),
    body:FutureBuilder<Map<String,dynamic>>(future:api.detail(id),builder:(c,s){
      if(s.connectionState==ConnectionState.waiting)return const Center(child:CircularProgressIndicator());
      if(s.hasError)return Center(child:Text('Unable to load: '+s.error.toString()));
      final d=s.data!;final text=d['text']?.toString()??'';
      return ListView(padding:const EdgeInsets.all(20),children:[
        Text(d['filename']?.toString()??'Document',style:Theme.of(c).textTheme.titleLarge),
        Text((d['engine']??'').toString()+' • '+(d['language']??'').toString()),
        Card(child:Padding(padding:const EdgeInsets.all(18),child:SelectableText(text))),
        OutlinedButton.icon(onPressed:text.isEmpty?null:()async{await Clipboard.setData(ClipboardData(text:text));},
          icon:const Icon(Icons.copy),label:const Text('Copy extracted text'))
      ]);
    }));
}
class Settings extends StatelessWidget {
  const Settings({required this.themes,super.key});final ThemeController themes;
  @override Widget build(BuildContext c)=>SafeArea(child:ListView(padding:const EdgeInsets.all(20),children:[
    Text('Settings',style:Theme.of(c).textTheme.headlineSmall?.copyWith(fontWeight:FontWeight.w800)),
    const Text('Make Smart OCR feel right for you.'),const SizedBox(height:22),
    Text('Appearance',style:Theme.of(c).textTheme.titleMedium),
    Card(child:Column(children:[
      _ThemeChoice(themes:themes,mode:ThemeMode.system,title:'System default',icon:Icons.brightness_auto),
      const Divider(height:1),
      _ThemeChoice(themes:themes,mode:ThemeMode.light,title:'Light',icon:Icons.light_mode),
      const Divider(height:1),
      _ThemeChoice(themes:themes,mode:ThemeMode.dark,title:'Dark',icon:Icons.dark_mode)
    ])),
    const SizedBox(height:22),Text('OCR service',style:Theme.of(c).textTheme.titleMedium),
    Card(child:const ListTile(leading:Icon(Icons.dns_outlined),title:Text('API endpoint'),subtitle:Text(apiBaseUrl))),
    const SizedBox(height:22),Text('About',style:Theme.of(c).textTheme.titleMedium),
    const Card(child:ListTile(leading:Icon(Icons.document_scanner),title:Text('Smart OCR'),subtitle:Text('Version 1.0.0 • Scan. Recognize. Organize.'))),
    const Text('Development build: sign-in is not implemented yet. Use HTTPS and add authentication before exposing the service to multiple users.')
  ]));
}
class _ThemeChoice extends StatelessWidget {
  const _ThemeChoice({required this.themes,required this.mode,required this.title,required this.icon});
  final ThemeController themes;final ThemeMode mode;final String title;final IconData icon;
  @override Widget build(BuildContext c)=>AnimatedBuilder(animation:themes,builder:(_,__)=>RadioListTile<ThemeMode>(
    value:mode,groupValue:themes.mode,onChanged:(v){if(v!=null)themes.set(v);},secondary:Icon(icon),title:Text(title)));
}
