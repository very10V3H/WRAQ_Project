# Minecraft 客户端运行期间的检查

编译前先只读检查 Minecraft 客户端进程，包括 Gradle 启动的开发客户端。Windows 下可用 WMIC 或 Get-CimInstance 查看 java.exe、javaw.exe 的启动参数，识别 forgeclientuserdev、net.minecraft.client.main.Main 等客户端标记。仅有 GradleDaemon 不代表客户端正在运行。

客户端运行时只做静态检查，跳过编译及会触发编译的构建、测试任务，不关闭客户端。用户明确要求只做静态检查时，无论进程状态如何均不编译。
