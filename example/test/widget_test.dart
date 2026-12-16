import 'package:material_ui/material_ui.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:phorify_example/main.dart';

void main() {
  testWidgets('Demo page renders phone field and verify button', (WidgetTester tester) async {
    await tester.pumpWidget(const MaterialApp(home: DemoPage()));

    expect(find.text('Phorify demo'), findsOneWidget);
    expect(find.byType(TextField), findsOneWidget);
    expect(find.text('Verify'), findsOneWidget);
  });

  testWidgets('Empty phone shows validation message', (WidgetTester tester) async {
    await tester.pumpWidget(const MaterialApp(home: DemoPage()));

    await tester.tap(find.text('Verify'));
    await tester.pump();

    expect(find.text('Enter a phone number.'), findsOneWidget);
  });
}
