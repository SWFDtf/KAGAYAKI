// Von KAGAYAKI erzeugt (./gradlew buildIos): WKWebView-Huelle um den Web-Build im Ordner "web".
import SwiftUI
import UniformTypeIdentifiers
import WebKit

@main
struct KagayakiApp: App {
    var body: some Scene {
        WindowGroup {
            GameView()
                .background(Color.black.ignoresSafeArea())
                .statusBarHidden()
                .persistentSystemOverlays(.hidden)
        }
    }
}

struct GameView: UIViewRepresentable {
    func makeUIView(context: Context) -> WKWebView {
        let configuration = WKWebViewConfiguration()
        // Feste Herkunft kagayaki://localhost: daran haengen die Spielstaende (IndexedDB).
        configuration.setURLSchemeHandler(BundleSchemeHandler(), forURLScheme: "kagayaki")
        configuration.websiteDataStore = .default()
        configuration.allowsInlineMediaPlayback = true
        configuration.mediaTypesRequiringUserActionForPlayback = []
        let view = WKWebView(frame: .zero, configuration: configuration)
        view.isOpaque = false
        view.backgroundColor = .black
        view.scrollView.backgroundColor = .black
        view.scrollView.bounces = false
        view.scrollView.contentInsetAdjustmentBehavior = .never
        #if DEBUG
        view.isInspectable = true
        #endif
        view.load(URLRequest(url: URL(string: "kagayaki://localhost/index.html")!))
        return view
    }

    func updateUIView(_ view: WKWebView, context: Context) {}
}

/// Liefert die Dateien aus dem Ordner "web" des App-Bundles aus.
final class BundleSchemeHandler: NSObject, WKURLSchemeHandler {
    private let root = Bundle.main.bundleURL.appendingPathComponent("web").standardizedFileURL

    func webView(_ webView: WKWebView, start task: WKURLSchemeTask) {
        let url = task.request.url!
        let file = root.appendingPathComponent(url.path).standardizedFileURL
        let data = file.path.hasPrefix(root.path + "/") ? try? Data(contentsOf: file) : nil
        let headers = [
            "Content-Type": Self.mimeType(file.pathExtension),
            "Content-Length": String(data?.count ?? 0),
        ]
        task.didReceive(HTTPURLResponse(url: url, statusCode: data == nil ? 404 : 200,
                                        httpVersion: "HTTP/1.1", headerFields: headers)!)
        task.didReceive(data ?? Data())
        task.didFinish()
    }

    // start antwortet synchron, es gibt nichts abzubrechen.
    func webView(_ webView: WKWebView, stop task: WKURLSchemeTask) {}

    private static func mimeType(_ pathExtension: String) -> String {
        switch pathExtension.lowercased() {
        case "html": return "text/html; charset=utf-8"
        case "js": return "text/javascript; charset=utf-8"
        case "wasm": return "application/wasm"
        case "txt", "vjava": return "text/plain; charset=utf-8"
        default:
            return UTType(filenameExtension: pathExtension)?.preferredMIMEType ?? "application/octet-stream"
        }
    }
}
