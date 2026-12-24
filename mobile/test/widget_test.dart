import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:smart_ocr_mobile/main.dart';

void main() {
  TestWidgetsFlutterBinding.ensureInitialized();

  setUp(() => SharedPreferences.setMockInitialValues({}));

  testWidgets('home dashboard and navigation render', (tester) async {
    final themes = ThemeController();
    await themes.load();
    await tester.pumpWidget(SmartOcrApp(themes: themes));
    await tester.pumpAndSettle();

    expect(find.text('Smart OCR'), findsOneWidget);
    expect(find.text('Scan document'), findsOneWidget);
    expect(find.text('Home'), findsOneWidget);
    expect(find.text('History'), findsOneWidget);
    expect(find.text('Settings'), findsOneWidget);
  });

  testWidgets('theme can be changed from settings', (tester) async {
    final themes = ThemeController();
    await themes.load();
    await tester.pumpWidget(SmartOcrApp(themes: themes));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Settings'));
    await tester.pumpAndSettle();
    await tester.tap(find.text('Dark'));
    await tester.pumpAndSettle();

    expect(themes.mode, ThemeMode.dark);
  });
}
