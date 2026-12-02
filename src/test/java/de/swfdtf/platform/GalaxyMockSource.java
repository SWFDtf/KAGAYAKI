package de.swfdtf.platform;

/** C-Quelltext der Mock-Galaxy-Bibliothek ({@code #2836}) mit der {@code GalaxyFlat_*}-Schicht. */
final class GalaxyMockSource {

    static final String C = """
            #include <stdbool.h>
            #include <stdint.h>
            #include <string.h>
            #ifdef _WIN32
            #define X __declspec(dllexport)
            #else
            #define X __attribute__((visibility("default")))
            #endif
            static int inits, shutdowns, processed;
            static char achs[16][64];
            static int nach;
            static char files[8][64];
            static unsigned char fdata[8][256];
            static int fsize[8];
            static int nfiles;
            static int findFile(const char* n) {
                for (int i = 0; i < nfiles; i++) if (!strcmp(files[i], n)) return i;
                return -1;
            }
            X bool GalaxyFlat_Init(const char* id, const char* secret) {
                inits++;
                return !strcmp(id, "client-1") && !strcmp(secret, "secret-1");
            }
            X bool GalaxyFlat_SignIn(void) {
            #ifdef FAIL_SIGNIN
                return false;
            #else
                return true;
            #endif
            }
            X void GalaxyFlat_ProcessData(void) { processed++; }
            X void GalaxyFlat_Shutdown(void) { shutdowns++; }
            X uint64_t GalaxyFlat_UserId(void) { return 1234567890123ULL; }
            X bool GalaxyFlat_SetAchievement(const char* n) {
                for (int i = 0; i < nach; i++) if (!strcmp(achs[i], n)) return true;
                if (nach >= 16) return false;
                strncpy(achs[nach++], n, 63);
                return true;
            }
            X bool GalaxyFlat_GetAchievement(const char* n, bool* out) {
                *out = false;
                for (int i = 0; i < nach; i++) if (!strcmp(achs[i], n)) *out = true;
                return true;
            }
            X bool GalaxyFlat_CloudWrite(const char* n, const void* d, int32_t len) {
                if (len > 256) return false;
                int i = findFile(n);
                if (i < 0) { if (nfiles >= 8) return false; i = nfiles++; strncpy(files[i], n, 63); }
                memcpy(fdata[i], d, len);
                fsize[i] = len;
                return true;
            }
            X int32_t GalaxyFlat_CloudSize(const char* n) { int i = findFile(n); return i < 0 ? -1 : fsize[i]; }
            X int32_t GalaxyFlat_CloudRead(const char* n, void* d, int32_t cap) {
                int i = findFile(n);
                if (i < 0) return 0;
                int c = fsize[i] < cap ? fsize[i] : cap;
                memcpy(d, fdata[i], c);
                return c;
            }
            X int Mock_ProcessedCount(void) { return processed; }
            X int Mock_ShutdownCount(void) { return shutdowns; }
            """;

    private GalaxyMockSource() {
    }
}
