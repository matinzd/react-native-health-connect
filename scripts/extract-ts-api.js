/**
 * Writes the public TS API shapes that SdkParityTest compares to connect-client:
 * record, result and aggregate fields, permissions, numeric constants and the native spec methods.
 *
 *   node scripts/extract-ts-api.js          regenerate android/sdk-parity/ts-api.json
 *   node scripts/extract-ts-api.js --check  fail if the checked-in file is out of date
 */
const fs = require('fs');
const path = require('path');
const ts = require('typescript');

const root = path.resolve(__dirname, '..');
const outFile = path.join(root, 'android/sdk-parity/ts-api.json');

function extract() {
  const config = ts.readConfigFile(
    path.join(root, 'tsconfig.json'),
    ts.sys.readFile
  );
  const { options } = ts.parseJsonConfigFileContent(
    config.config,
    ts.sys,
    root
  );
  const files = ['src/index.tsx', 'src/NativeHealthConnect.ts'].map((f) =>
    path.join(root, f)
  );
  const program = ts.createProgram(files, options);
  const checker = program.getTypeChecker();

  const exportsOf = (file) => {
    const source = program.getSourceFile(path.join(root, file));
    const symbols = checker.getExportsOfModule(
      checker.getSymbolAtLocation(source)
    );
    return new Map(
      symbols.map((s) => [
        s.name,
        // eslint-disable-next-line no-bitwise
        (s.flags & ts.SymbolFlags.Alias) !== 0
          ? checker.getAliasedSymbol(s)
          : s,
      ])
    );
  };
  const api = exportsOf('src/index.tsx');
  const declaredType = (name) => checker.getDeclaredTypeOfSymbol(api.get(name));
  const members = (type) => (type.isUnion() ? type.types : [type]);
  const literals = (type) =>
    members(type)
      .map((t) => t.value)
      .sort();
  const propertyType = (type, name) =>
    checker.getTypeOfSymbol(type.getProperty(name));
  const sortedObject = (entries) =>
    Object.fromEntries(
      entries.sort(([a], [b]) => (a < b ? -1 : a > b ? 1 : 0))
    );

  // Property names of each union member, keyed by its `recordType` literal.
  const fieldsByRecordType = (unionName) =>
    sortedObject(
      members(declaredType(unionName)).map((t) => [
        propertyType(t, 'recordType').value,
        checker
          .getPropertiesOfType(t)
          .map((p) => p.name)
          .sort(),
      ])
    );

  // `accessType:recordType` pairs of a permission array type.
  const permissionPairs = (arrayType) => {
    const pairs = members(checker.getTypeArguments(arrayType)[0]).flatMap((t) =>
      literals(propertyType(t, 'accessType')).flatMap((access) =>
        literals(propertyType(t, 'recordType')).map(
          (record) => `${access}:${record}`
        )
      )
    );
    return [...new Set(pairs)].sort();
  };
  const signature = (name) =>
    checker.getSignaturesOfType(
      checker.getTypeOfSymbol(api.get(name)),
      ts.SignatureKind.Call
    )[0];
  const requestParam = checker.getTypeOfSymbol(
    signature('requestPermission').parameters[0]
  );
  const grantedReturn = checker.getTypeArguments(
    signature('getGrantedPermissions').getReturnType()
  )[0];

  // Numeric members of exported `const X = { ... }` objects and enums. Values come from the
  // initializers, because objects without `as const` have the type `number`.
  const constants = [];
  for (const [name, symbol] of api) {
    const declaration = symbol.valueDeclaration;
    if (!declaration) continue;
    if (ts.isEnumDeclaration(declaration)) {
      constants.push([
        name,
        sortedObject(
          declaration.members.map((m) => [
            m.name.getText(),
            checker.getConstantValue(m),
          ])
        ),
      ]);
    } else if (
      ts.isVariableDeclaration(declaration) &&
      declaration.initializer
    ) {
      let init = declaration.initializer;
      while (ts.isAsExpression(init) || ts.isParenthesizedExpression(init))
        init = init.expression;
      if (!ts.isObjectLiteralExpression(init)) continue;
      const values = init.properties
        .filter(
          (p) =>
            ts.isPropertyAssignment(p) && ts.isNumericLiteral(p.initializer)
        )
        .map((p) => [p.name.getText(), Number(p.initializer.text)]);
      if (values.length) constants.push([name, sortedObject(values)]);
    }
  }

  const spec = exportsOf('src/NativeHealthConnect.ts');
  const turboModule = checker
    .getPropertiesOfType(
      checker.getDeclaredTypeOfSymbol(spec.get('Spec')).getBaseTypes()[0]
    )
    .map((p) => p.name);
  const nativeMethods = checker
    .getPropertiesOfType(checker.getDeclaredTypeOfSymbol(spec.get('Spec')))
    .map((p) => p.name)
    .filter((n) => !turboModule.includes(n))
    .sort();

  return {
    recordTypes: literals(declaredType('RecordType')),
    records: fieldsByRecordType('HealthConnectRecord'),
    results: fieldsByRecordType('HealthConnectRecordResult'),
    aggregates: fieldsByRecordType('AggregateRecordResult'),
    requestPermissions: permissionPairs(requestParam),
    grantedPermissions: permissionPairs(grantedReturn),
    constants: sortedObject(constants),
    nativeMethods,
  };
}

const json = JSON.stringify(extract(), null, 2) + '\n';
if (process.argv.includes('--check')) {
  const current = fs.existsSync(outFile)
    ? fs.readFileSync(outFile, 'utf8')
    : '';
  if (current !== json) {
    console.error(
      `${path.relative(
        root,
        outFile
      )} is out of date. Run \`yarn parity:ts\` and commit the result.`
    );
    process.exit(1);
  }
} else {
  fs.mkdirSync(path.dirname(outFile), { recursive: true });
  fs.writeFileSync(outFile, json);
}
