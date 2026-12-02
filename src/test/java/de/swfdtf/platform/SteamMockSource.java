package de.swfdtf.platform;

/** C-Quelltext der Mock-{@code steam_api64}-Bibliothek ({@code #2835}); exportiert zusätzlich {@code Mock_*}-Zähler. */
final class SteamMockSource {

    static final String C = """
            #include <stdbool.h>
            #include <stdint.h>
            #include <string.h>
            #ifdef _WIN32
            #define X __declspec(dllexport)
            #else
            #define X __attribute__((visibility("default")))
            #endif
            typedef struct { void** vptr; uint8_t flags; int32_t id; } CB;
            static int runs, stores, cbSize, cbId, registered;
            static CB* cb;
            static int fire = -1;
            static char achs[16][64];
            static int nach;
            static char statNames[8][64];
            static int statVals[8];
            static int nstat;
            static char files[8][64];
            static unsigned char fdata[8][256];
            static int fsize[8];
            static int nfiles;
            static int findFile(const char* n) {
                for (int i = 0; i < nfiles; i++) if (!strcmp(files[i], n)) return i;
                return -1;
            }
            static int findStat(const char* n) {
                for (int i = 0; i < nstat; i++) if (!strcmp(statNames[i], n)) return i;
                return -1;
            }
            X bool SteamAPI_Init(void) {
            #ifdef FAIL_INIT
                return false;
            #else
                return true;
            #endif
            }
            X void SteamAPI_Shutdown(void) { }
            X void SteamAPI_RunCallbacks(void) {
                runs++;
                if (cb && fire >= 0) {
                    unsigned char p[12] = {0};
                    p[0] = (unsigned char) fire;
                    fire = -1;
                    cbSize = ((int (*)(void*)) cb->vptr[2])(cb);
                    ((void (*)(void*, void*)) cb->vptr[0])(cb, p);
                }
            }
            X void SteamAPI_RegisterCallback(CB* c, int id) { cb = c; cbId = id; registered++; c->flags |= 1; }
            X void SteamAPI_UnregisterCallback(CB* c) { if (cb == c) { cb = 0; registered--; } }
            X void* SteamAPI_SteamUserStats_v012(void) { static char o; return &o; }
            X void* SteamAPI_SteamUser_v023(void) { static char o; return &o; }
            X void* SteamAPI_SteamRemoteStorage_v016(void) { static char o; return &o; }
            X bool SteamAPI_ISteamUserStats_RequestCurrentStats(void* s) { return true; }
            X bool SteamAPI_ISteamUserStats_SetAchievement(void* s, const char* n) {
                for (int i = 0; i < nach; i++) if (!strcmp(achs[i], n)) return true;
                if (nach >= 16) return false;
                strncpy(achs[nach++], n, 63);
                return true;
            }
            X bool SteamAPI_ISteamUserStats_GetAchievement(void* s, const char* n, bool* out) {
                *out = false;
                for (int i = 0; i < nach; i++) if (!strcmp(achs[i], n)) *out = true;
                return true;
            }
            X bool SteamAPI_ISteamUserStats_StoreStats(void* s) { stores++; return true; }
            X bool SteamAPI_ISteamUserStats_SetStatInt32(void* s, const char* n, int32_t v) {
                int i = findStat(n);
                if (i < 0) { if (nstat >= 8) return false; i = nstat++; strncpy(statNames[i], n, 63); }
                statVals[i] = v;
                return true;
            }
            X bool SteamAPI_ISteamUserStats_GetStatInt32(void* s, const char* n, int32_t* out) {
                int i = findStat(n);
                if (i < 0) return false;
                *out = statVals[i];
                return true;
            }
            X uint64_t SteamAPI_ISteamUser_GetSteamID(void* s) { return 76561198000000042ULL; }
            X bool SteamAPI_ISteamRemoteStorage_FileWrite(void* s, const char* n, const void* d, int32_t len) {
                if (len > 256) return false;
                int i = findFile(n);
                if (i < 0) { if (nfiles >= 8) return false; i = nfiles++; strncpy(files[i], n, 63); }
                memcpy(fdata[i], d, len);
                fsize[i] = len;
                return true;
            }
            X bool SteamAPI_ISteamRemoteStorage_FileExists(void* s, const char* n) { return findFile(n) >= 0; }
            X int32_t SteamAPI_ISteamRemoteStorage_GetFileSize(void* s, const char* n) {
                int i = findFile(n);
                return i < 0 ? 0 : fsize[i];
            }
            X int32_t SteamAPI_ISteamRemoteStorage_FileRead(void* s, const char* n, void* d, int32_t len) {
                int i = findFile(n);
                if (i < 0) return 0;
                int c = fsize[i] < len ? fsize[i] : len;
                memcpy(d, fdata[i], c);
                return c;
            }
            X bool SteamAPI_ISteamRemoteStorage_GetQuota(void* s, uint64_t* total, uint64_t* avail) {
                int used = 0;
                for (int i = 0; i < nfiles; i++) used += fsize[i];
                *total = 1000000;
                *avail = 1000000 - used;
                return true;
            }
            X int Mock_RunCallbacksCount(void) { return runs; }
            X int Mock_StoreStatsCount(void) { return stores; }
            X int Mock_AchievementCount(void) { return nach; }
            X int Mock_CallbackSize(void) { return cbSize; }
            X int Mock_CallbackId(void) { return cbId; }
            X int Mock_RegisteredCallbacks(void) { return registered; }
            X void Mock_FireOverlay(int active) { fire = active; }
            """;

    private SteamMockSource() {
    }
}
