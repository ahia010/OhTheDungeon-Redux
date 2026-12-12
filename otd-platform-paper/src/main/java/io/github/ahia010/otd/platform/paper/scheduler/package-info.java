/**
 * Paper 调度器适配层。
 *
 * <p>本包负责把公共任务契约映射到 Paper/Bukkit 调度机制。异步任务仅可执行
 * 不访问 Bukkit 世界状态的计算或 I/O；世界、区块、方块、实体、库存和事件操作
 * 必须提交到服务器主线程，并受插件生命周期管理。</p>
 */
package io.github.ahia010.otd.platform.paper.scheduler;
