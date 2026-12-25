/*---------------------------------------------------------------------------------------------
 * KAGAYAKI vJava Extension for VS Code / Cursor / VSCodium
 *
 * Bridges VS Code natively (zero external npm dependencies) to:
 *   1. KAGAYAKI LSP 3.17 Server (de.swfdtf.lsp.VJavaLanguageServer --stdio)
 *      -> Incremental CST diagnostics, semantic tokens, completion, hover, goto-def,
 *         references, rename, document symbols & formatting (vjfmt).
 *   2. KAGAYAKI DAP Debug Adapter (de.swfdtf.lsp.VJavaDebugAdapter --stdio)
 *      -> Breakpoints, step / step-back, variable & call-stack inspection.
 *
 * Clean Degradation: If Java 21 or the KAGAYAKI classpath is unavailable, the extension
 * falls back silently to TextMate highlighting, language-configuration, themes & snippets.
 *-------------------------------------------------------------------------------------------*/
'use strict';

const vscode = require('vscode');
const cp = require('child_process');
const fs = require('fs');
const path = require('path');

let lspProcess = null;
let nextRequestId = 1;
const pendingRequests = new Map();
let readBuffer = Buffer.alloc(0);
let statusItem = null;
let outputChannel = null;
const diagnosticCollection = vscode.languages.createDiagnosticCollection('vjava');

const TOKEN_TYPES = [
  'label', 'character', 'asset', 'variable', 'function',
  'keyword', 'string', 'number', 'comment', 'namespace'
];
const TOKEN_MODIFIERS = ['mutable', 'deprecated'];
const SEMANTIC_LEGEND = new vscode.SemanticTokensLegend(TOKEN_TYPES, TOKEN_MODIFIERS);

function activate(context) {
  outputChannel = vscode.window.createOutputChannel('KAGAYAKI vJava');
  statusItem = vscode.window.createStatusBarItem(vscode.StatusBarAlignment.Right, 95);
  statusItem.text = '$(sparkle) vJava';
  statusItem.command = 'vjava.serverStatus';
  statusItem.show();

  context.subscriptions.push(outputChannel, statusItem, diagnosticCollection);

  context.subscriptions.push(
    vscode.commands.registerCommand('vjava.restartLanguageServer', () => startLanguageServer(context)),
    vscode.commands.registerCommand('vjava.serverStatus', showServerStatus),
    vscode.debug.registerDebugAdapterDescriptorFactory('vjava', new VJavaDebugAdapterFactory())
  );

  startLanguageServer(context);
}

function deactivate() {
  stopLanguageServer();
}

function findEngineClasspath() {
  const cfg = vscode.workspace.getConfiguration('vjava');
  const configured = cfg.get('engineClasspath', '').trim();
  if (configured) {
    return configured;
  }
  const folders = vscode.workspace.workspaceFolders || [];
  for (const folder of folders) {
    const root = folder.uri.fsPath;
    const classesDir = path.join(root, 'build', 'classes', 'java', 'main');
    const resourcesDir = path.join(root, 'build', 'resources', 'main');
    const libsDir = path.join(root, 'build', 'libs');
    if (fs.existsSync(path.join(classesDir, 'de', 'swfdtf', 'lsp', 'VJavaLanguageServer.class'))) {
      const entries = [classesDir];
      if (fs.existsSync(resourcesDir)) entries.push(resourcesDir);
      const installLibs = path.join(root, 'build', 'install', 'KAGAYAKI', 'lib');
      if (fs.existsSync(installLibs)) {
        entries.push(path.join(installLibs, '*'));
      } else if (fs.existsSync(libsDir)) {
        entries.push(path.join(libsDir, '*'));
      }
      return entries.join(path.delimiter);
    }
  }
  return null;
}

function startLanguageServer(context) {
  stopLanguageServer();
  const cfg = vscode.workspace.getConfiguration('vjava');
  if (!cfg.get('lsp.enabled', true)) {
    statusItem.text = '$(sparkle) vJava (TextMate)';
    statusItem.tooltip = 'LSP deaktiviert — statisches TextMate-Highlighting aktiv.';
    return;
  }

  const classpath = findEngineClasspath();
  if (!classpath) {
    statusItem.text = '$(sparkle) vJava (TextMate)';
    statusItem.tooltip = 'KAGAYAKI-Engine-Klassen nicht gefunden — TextMate-Fallback aktiv.';
    return;
  }

  const javaCmd = cfg.get('javaPath', 'java');
  try {
    lspProcess = cp.spawn(javaCmd, ['-cp', classpath, 'de.swfdtf.lsp.VJavaLanguageServer', '--stdio'], {
      stdio: ['pipe', 'pipe', 'pipe']
    });
  } catch (err) {
    outputChannel.appendLine(`[vJava LSP] Start fehlgeschlagen: ${err.message}`);
    statusItem.text = '$(warning) vJava (Fallback)';
    return;
  }

  statusItem.text = '$(sync~spin) vJava LSP';
  lspProcess.stdout.on('data', onLspData);
  lspProcess.stderr.on('data', (chunk) => outputChannel.appendLine(chunk.toString('utf8')));
  lspProcess.on('exit', (code) => {
    outputChannel.appendLine(`[vJava LSP] beendet (Exit ${code})`);
    lspProcess = null;
    statusItem.text = '$(sparkle) vJava (Fallback)';
  });

  initializeLsp(context);
}

function stopLanguageServer() {
  if (lspProcess) {
    try {
      sendNotification('exit', {});
      lspProcess.kill();
    } catch (_) {}
    lspProcess = null;
  }
  pendingRequests.clear();
  readBuffer = Buffer.alloc(0);
}

async function initializeLsp(context) {
  const folders = (vscode.workspace.workspaceFolders || []).map((f) => ({
    uri: f.uri.toString(),
    name: f.name
  }));
  try {
    await sendRequest('initialize', {
      processId: process.pid,
      rootUri: folders.length > 0 ? folders[0].uri : null,
      workspaceFolders: folders,
      capabilities: {
        textDocument: {
          semanticTokens: {
            tokenTypes: TOKEN_TYPES,
            tokenModifiers: TOKEN_MODIFIERS,
            requests: { full: true }
          },
          completion: { completionItem: { snippetSupport: true } }
        }
      }
    });
    sendNotification('initialized', {});
    statusItem.text = '$(check) vJava LSP';
    statusItem.tooltip = 'KAGAYAKI Language Server aktiv (semantisches Highlighting & CST-Diagnosen).';
    registerProviders(context);
    for (const doc of vscode.workspace.textDocuments) {
      if (doc.languageId === 'vjava') {
        didOpenDocument(doc);
      }
    }
  } catch (err) {
    outputChannel.appendLine(`[vJava LSP] Initialize-Fehler: ${err.message}`);
    statusItem.text = '$(sparkle) vJava (Fallback)';
  }
}

let providersRegistered = false;
function registerProviders(context) {
  if (providersRegistered) return;
  providersRegistered = true;

  const selector = { language: 'vjava' };
  context.subscriptions.push(
    vscode.workspace.onDidOpenTextDocument((doc) => doc.languageId === 'vjava' && didOpenDocument(doc)),
    vscode.workspace.onDidChangeTextDocument((e) => {
      if (e.document.languageId === 'vjava') didChangeDocument(e.document);
    }),
    vscode.workspace.onDidCloseTextDocument((doc) => {
      if (doc.languageId === 'vjava') {
        sendNotification('textDocument/didClose', { textDocument: { uri: doc.uri.toString() } });
        diagnosticCollection.delete(doc.uri);
      }
    }),
    vscode.languages.registerDocumentSemanticTokensProvider(selector, {
      async provideDocumentSemanticTokens(doc) {
        const res = await sendRequest('textDocument/semanticTokens/full', {
          textDocument: { uri: doc.uri.toString() }
        });
        if (!res || !Array.isArray(res.data)) return null;
        return new vscode.SemanticTokens(new Uint32Array(res.data), res.resultId);
      }
    }, SEMANTIC_LEGEND),
    vscode.languages.registerHoverProvider(selector, {
      async provideHover(doc, pos) {
        const res = await sendRequest('textDocument/hover', {
          textDocument: { uri: doc.uri.toString() },
          position: { line: pos.line, character: pos.character }
        });
        if (!res || !res.contents) return null;
        const val = typeof res.contents === 'string' ? res.contents : (res.contents.value || '');
        return new vscode.Hover(new vscode.MarkdownString(val));
      }
    }),
    vscode.languages.registerDefinitionProvider(selector, {
      async provideDefinition(doc, pos) {
        const res = await sendRequest('textDocument/definition', {
          textDocument: { uri: doc.uri.toString() },
          position: { line: pos.line, character: pos.character }
        });
        return toLocations(res);
      }
    }),
    vscode.languages.registerReferenceProvider(selector, {
      async provideReferences(doc, pos, ctx) {
        const res = await sendRequest('textDocument/references', {
          textDocument: { uri: doc.uri.toString() },
          position: { line: pos.line, character: pos.character },
          context: { includeDeclaration: ctx.includeDeclaration }
        });
        return toLocations(res);
      }
    }),
    vscode.languages.registerCompletionItemProvider(selector, {
      async provideCompletionItems(doc, pos) {
        const res = await sendRequest('textDocument/completion', {
          textDocument: { uri: doc.uri.toString() },
          position: { line: pos.line, character: pos.character }
        });
        const items = Array.isArray(res) ? res : (res && Array.isArray(res.items) ? res.items : []);
        return items.map((it) => {
          const ci = new vscode.CompletionItem(it.label);
          if (it.detail) ci.detail = it.detail;
          if (it.insertTextFormat === 2 && it.insertText) {
            ci.insertText = new vscode.SnippetString(it.insertText);
          }
          return ci;
        });
      }
    }, '.', ':'),
    vscode.languages.registerDocumentFormattingEditProvider(selector, {
      async provideDocumentFormattingEdits(doc, options) {
        const res = await sendRequest('textDocument/formatting', {
          textDocument: { uri: doc.uri.toString() },
          options: { tabSize: options.tabSize, insertSpaces: options.insertSpaces }
        });
        if (!Array.isArray(res)) return [];
        return res.map((ed) => vscode.TextEdit.replace(toRange(ed.range), ed.newText));
      }
    })
  );
}

function didOpenDocument(doc) {
  sendNotification('textDocument/didOpen', {
    textDocument: { uri: doc.uri.toString(), languageId: 'vjava', version: doc.version, text: doc.getText() }
  });
}

function didChangeDocument(doc) {
  sendNotification('textDocument/didChange', {
    textDocument: { uri: doc.uri.toString(), version: doc.version },
    contentChanges: [{ text: doc.getText() }]
  });
}

async function showServerStatus() {
  if (!lspProcess) {
    vscode.window.showInformationMessage('vJava: TextMate-Fallback aktiv (kein laufender LSP-Prozess).');
    return;
  }
  try {
    const res = await sendRequest('vjava/serverStatus', {});
    outputChannel.clear();
    outputChannel.appendLine(typeof res === 'string' ? res : JSON.stringify(res, null, 2));
    outputChannel.show(true);
  } catch (err) {
    vscode.window.showWarningMessage(`vJava Server-Status nicht verfügbar: ${err.message}`);
  }
}

class VJavaDebugAdapterFactory {
  createDebugAdapterDescriptor() {
    const cpPath = findEngineClasspath();
    const javaCmd = vscode.workspace.getConfiguration('vjava').get('javaPath', 'java');
    if (!cpPath) {
      throw new Error('KAGAYAKI engineClasspath nicht gefunden.');
    }
    return new vscode.DebugAdapterExecutable(javaCmd, [
      '-cp', cpPath, 'de.swfdtf.lsp.VJavaDebugAdapter', '--stdio'
    ]);
  }
}

function sendRequest(method, params) {
  if (!lspProcess || !lspProcess.stdin.writable) {
    return Promise.reject(new Error('LSP not running'));
  }
  const id = nextRequestId++;
  const payload = JSON.stringify({ jsonrpc: '2.0', id, method, params });
  writeMessage(payload);
  return new Promise((resolve, reject) => {
    pendingRequests.set(id, { resolve, reject });
  });
}

function sendNotification(method, params) {
  if (!lspProcess || !lspProcess.stdin.writable) return;
  writeMessage(JSON.stringify({ jsonrpc: '2.0', method, params }));
}

function writeMessage(body) {
  const bytes = Buffer.from(body, 'utf8');
  const header = Buffer.from(`Content-Length: ${bytes.length}\r\n\r\n`, 'ascii');
  lspProcess.stdin.write(Buffer.concat([header, bytes]));
}

function onLspData(chunk) {
  readBuffer = Buffer.concat([readBuffer, chunk]);
  while (true) {
    const sep = readBuffer.indexOf('\r\n\r\n');
    if (sep < 0) break;
    const header = readBuffer.slice(0, sep).toString('ascii');
    const match = /Content-Length:\s*(\d+)/i.exec(header);
    if (!match) {
      readBuffer = readBuffer.slice(sep + 4);
      continue;
    }
    const len = parseInt(match[1], 10);
    const total = sep + 4 + len;
    if (readBuffer.length < total) break;
    const body = readBuffer.slice(sep + 4, total).toString('utf8');
    readBuffer = readBuffer.slice(total);
    try {
      handleMessage(JSON.parse(body));
    } catch (_) {}
  }
}

function handleMessage(msg) {
  if (msg.id !== undefined && pendingRequests.has(msg.id)) {
    const { resolve, reject } = pendingRequests.get(msg.id);
    pendingRequests.delete(msg.id);
    if (msg.error) reject(new Error(msg.error.message || 'LSP error'));
    else resolve(msg.result);
  } else if (msg.method === 'textDocument/publishDiagnostics' && msg.params) {
    const uri = vscode.Uri.parse(msg.params.uri);
    const diags = (msg.params.diagnostics || []).map((d) => {
      const sev = d.severity === 1 ? vscode.DiagnosticSeverity.Error
        : d.severity === 2 ? vscode.DiagnosticSeverity.Warning
        : vscode.DiagnosticSeverity.Information;
      const diag = new vscode.Diagnostic(toRange(d.range), d.message, sev);
      if (d.code !== undefined) diag.code = d.code;
      diag.source = 'vjava';
      return diag;
    });
    diagnosticCollection.set(uri, diags);
  }
}

function toRange(r) {
  return new vscode.Range(r.start.line, r.start.character, r.end.line, r.end.character);
}

function toLocations(res) {
  if (!res) return [];
  const arr = Array.isArray(res) ? res : [res];
  return arr.map((l) => new vscode.Location(vscode.Uri.parse(l.uri), toRange(l.range)));
}

module.exports = { activate, deactivate };
