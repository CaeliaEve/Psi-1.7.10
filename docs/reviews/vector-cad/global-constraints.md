## 全局约束

- 实际工程 E:/codex/Psi-1.7.10，分支 port/legacy-foundation，阶段基线 1131a406987aa13743c43546a8f9d6e56d572ee8；参考 E:/codex/Psi-master 与 E:/codex/ae2/GTNH/Angelica-master 只读。
- 用户批准路线 A、完整移植全部 Psi110 内容、Angelica 必需；本阶段结束不能声称完整移植完成。
- 保留已有174个测试的名称和数量、两种真实 Mixin 启动顺序和所有原生伤害/网络断言，不通过削弱旧断言解决新代码失败。
- 平台/依赖锁/strict verification 不变；所有新基础 Psi 类 major52，common/API/entry 无直接 client/LWJGL/GLSM 符号。
- 保留 maxParallelForks=1、forkEvery=1、16m/128m 测试 heap；不删除原生 FML streams/Log4j hooks，不扩大 heap。
- 保留36个 CAD JSON 的原始字节；不改参考源、不推送/合并/发布，不删除旧计划工作区。
- 每个任务先有真实 assertion RED，编译失败/缺类不能冒充行为 RED。每次运行独立目录，保存 command/env/exit/output/XML，以及当次修改的全部源/config/build快照和 dispatch BASE。未改文件由 BASE 提供，不重复复制整个工程。
- 纯数学/编译测试使用真实生产类和字面期望；原生 CAD/tick 测试复用当前 release8 Forge fixture，不以 mock transport/伪 Tick 方法替代原生入口。
- 一次只分派一个实现者，每任务独立规格/质量审查，全部任务后整体审查。控制者执行独立 clean/full/artifact 验收。
- 尽量只跑当前改动的聚焦测试；每任务提交前一次完整 test/build。新运行不得混入旧 XML 冒充该次证据。
- 不增加未实现的子弹、世界施法、护甲事件、GUI/渲染功能。CAD component/message 覆盖保持36/38、3/16。

