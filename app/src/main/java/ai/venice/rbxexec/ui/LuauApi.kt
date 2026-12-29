package ai.venice.rbxexec.ui

val LUAU_API: List<String> = listOf(
    "local", "function", "end", "if", "then", "else", "elseif", "for", "while", "do",
    "return", "break", "in", "repeat", "until", "and", "or", "not", "true", "false", "nil",
    "task.spawn", "task.wait", "task.delay", "task.defer", "task.cancel",
    "game", "workspace", "script", "Players", "LocalPlayer", "Character",
    "game.Players", "game.Workspace", "game.ReplicatedStorage", "game.Lighting",
    "Instance.new", "Instance.fromExisting", "FindFirstChild", "WaitForChild",
    "GetChildren", "GetDescendants", "Destroy", "Clone", "Parent", "Name", "Value",
    "Humanoid", "HumanoidRootPart", "WalkSpeed", "JumpPower", "Health", "CFrame",
    "Position", "Vector3.new", "CFrame.new", "Color3.new", "UDim2.new", "Enum",
    "Connect", "Disconnect", "FireServer", "Fire",
    "getgenv", "hookfunction", "getrawmetatable", "setreadonly", "print", "warn",
    "pcall", "xpcall", "pairs", "ipairs", "next", "select", "tostring", "tonumber",
    "type", "typeof", "unpack", "string.format", "table.insert", "table.remove",
    "math.floor", "math.random", "os.clock", "os.time"
).sorted()
