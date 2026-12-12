/**
 * Paper 容器与库存适配层。
 *
 * <p>本包负责将平台无关的战利品结果写入 Bukkit 容器，并将玩家库存交互转换为
 * 上层 UI 或地牢服务可消费的数据。容器状态、库存读写和事件派发必须在主线程执行；
 * 战利品选择等纯计算不得依赖本包。</p>
 */
package io.github.ahia010.otd.platform.paper.inventory;
