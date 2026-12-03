#include <windows.h>
#include <string>
#include <cstring>

static std::string ExeDir() {
    char exe[MAX_PATH] = {};
    GetModuleFileNameA(nullptr, exe, MAX_PATH);
    std::string s = exe;
    const auto pos = s.find_last_of("\\/");
    if (pos != std::string::npos) return s.substr(0, pos + 1);
    return "";
}

static HWND FindGameWindow() {
    static const char* kClasses[] = {"LWJGL", "GLFW30", "GLFW32"};
    for (const char* cls : kClasses) {
        HWND hwnd = FindWindowA(cls, nullptr);
        if (hwnd) return hwnd;
    }
    HWND found = nullptr;
    EnumWindows([](HWND hwnd, LPARAM lp) -> BOOL {
        if (!IsWindowVisible(hwnd)) return TRUE;
        char cls[64] = {};
        GetClassNameA(hwnd, cls, sizeof(cls));
        if (strcmp(cls, "LWJGL") == 0 || strcmp(cls, "GLFW30") == 0 || strcmp(cls, "GLFW32") == 0) {
            *reinterpret_cast<HWND*>(lp) = hwnd;
            return FALSE;
        }
        return TRUE;
    }, reinterpret_cast<LPARAM>(&found));
    return found;
}

static void ShowInjectorError(const char* message) {
    MessageBoxA(nullptr, message, "Frenchify Inject", MB_ICONERROR | MB_TOPMOST);
}

int main()
{
#ifdef FRENCHIFY_LUNAR_INJECTOR
    const char* dllName = "ChatReaderLunar.dll";
#else
    const char* dllName = "ChatReader.dll";
#endif

    HWND hwnd = FindGameWindow();
    if (!hwnd) {
        ShowInjectorError("Jeu introuvable.\nLance Minecraft / Lunar Client d'abord.");
        return 1;
    }

    DWORD procId = 0;
    GetWindowThreadProcessId(hwnd, &procId);
    if (!procId) {
        ShowInjectorError("Impossible de recuperer le PID du jeu.");
        return 1;
    }

    const std::string dllPath = ExeDir() + dllName;

    if (GetFileAttributesA(dllPath.c_str()) == INVALID_FILE_ATTRIBUTES) {
        ShowInjectorError("DLL introuvable.\nPlacez l'injecteur et la DLL dans le meme repertoire.");
        return 1;
    }

    HANDLE hProc = OpenProcess(PROCESS_ALL_ACCESS, FALSE, procId);
    if (!hProc || hProc == INVALID_HANDLE_VALUE) {
        ShowInjectorError("Impossible d'ouvrir le processus.\nEssayez en administrateur.");
        return 1;
    }

    void* loc = VirtualAllocEx(hProc, nullptr, MAX_PATH, MEM_COMMIT | MEM_RESERVE, PAGE_READWRITE);
    if (!loc) {
        ShowInjectorError("Echec d'allocation memoire dans le jeu.");
        CloseHandle(hProc);
        return 1;
    }

    const size_t pathLen = dllPath.size() + 1;
    if (!WriteProcessMemory(hProc, loc, dllPath.c_str(), pathLen, nullptr)) {
        ShowInjectorError("Echec d'ecriture memoire dans le jeu.");
        VirtualFreeEx(hProc, loc, 0, MEM_RELEASE);
        CloseHandle(hProc);
        return 1;
    }

    HANDLE hThread = CreateRemoteThread(hProc, nullptr, 0,
                                        (LPTHREAD_START_ROUTINE)LoadLibraryA, loc, 0, nullptr);
    if (!hThread) {
        ShowInjectorError("Echec de creation du thread distant.");
        VirtualFreeEx(hProc, loc, 0, MEM_RELEASE);
        CloseHandle(hProc);
        return 1;
    }

    const DWORD wait = WaitForSingleObject(hThread, 15000);
    DWORD exitCode = 0;
    GetExitCodeThread(hThread, &exitCode);
    CloseHandle(hThread);
    VirtualFreeEx(hProc, loc, 0, MEM_RELEASE);
    CloseHandle(hProc);

    if (wait != WAIT_OBJECT_0) {
        ShowInjectorError("Injection timeout (15s).");
        return 1;
    }
    if (exitCode == 0) {
        ShowInjectorError("LoadLibrary a echoue dans le jeu.\nVerifie que la DLL est compatible.");
        return 1;
    }

    return 0;
}
