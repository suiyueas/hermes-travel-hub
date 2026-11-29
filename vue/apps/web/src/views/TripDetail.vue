<template>
  <div class="trip-detail" v-loading="loading" ref="exportArea">
    <template v-if="trip">
      <!-- ═══ 页头 ═══ -->
      <header class="detail-head">
        <button class="back-btn" @click="router.push('/trips')">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
            <line x1="19" y1="12" x2="5" y2="12"/><polyline points="12 19 5 12 12 5"/>
          </svg>
          返回
        </button>
        <div class="head-actions">
          <button class="action-btn emergency-btn" @click="openEmergencyAdjust">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"/><line x1="12" y1="9" x2="12" y2="13"/><line x1="12" y1="17" x2="12.01" y2="17"/>
            </svg>
            紧急调整
          </button>
          <button class="action-btn" @click="showAdjustDialog = true">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <path d="M12 2L2 7l10 5 10-5-10-5z"/>
            </svg>
            AI 调整
          </button>
          <button class="action-btn" :disabled="exporting" @click="exportImage">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <rect x="3" y="3" width="18" height="18" rx="2"/><circle cx="8.5" cy="8.5" r="1.5"/><polyline points="21 15 16 10 5 21"/>
            </svg>
            {{ exporting ? '导出中...' : '保存分享图' }}
          </button>
          <button class="action-btn" :disabled="exporting" title="会员权益：PDF 导出" @click="exportPdf">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/>
            </svg>
            导出 PDF
          </button>
          <button class="action-btn danger" @click="handleDelete">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
              <polyline points="3 6 5 6 21 6"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/>
            </svg>
            删除
          </button>
        </div>
      </header>

      <!-- ═══ 行程概览卡 ═══ -->
      <section class="overview-card">
        <div class="overview-main">
          <div class="status-row">
            <span class="trip-status" :class="trip.status">
              {{ trip.status === 'PUBLISHED' ? '已发布' : '草稿' }}
            </span>
            <button class="status-toggle" @click="toggleStatus">
              {{ trip.status === 'PUBLISHED' ? '切换为草稿' : '发布行程' }}
            </button>
          </div>
          <h1 class="trip-title">{{ trip.title || t('page.unnamedTrip') }}</h1>
        </div>
        <div class="overview-stats">
          <div class="stat-item">
            <span class="stat-label">出发日期</span>
            <span class="stat-value">{{ trip.startDate || '未定' }}</span>
          </div>
          <div class="stat-divider" />
          <div class="stat-item">
            <span class="stat-label">总天数</span>
            <span class="stat-value">{{ trip.days }} <small>天</small></span>
          </div>
          <div class="stat-divider" />
          <div class="stat-item">
            <span class="stat-label">总预算</span>
            <span class="stat-value accent">{{ trip.budgetTotal ? `¥${trip.budgetTotal.toLocaleString()}` : '未设定' }}</span>
          </div>
        </div>
      </section>

      <!-- ═══ 行程地图 ═══ -->
      <section class="section-block" v-if="mapPoints.length">
        <div class="section-head">
          <div class="section-label">
            <span class="label-line" />
            <span class="label-text">Map</span>
          </div>
          <h2 class="section-title">{{ t('page.tripMap') }}</h2>
        </div>

        <div class="map-day-filter">
          <button
            v-for="(_, idx) in parsedPlan"
            :key="idx"
            class="map-day-chip"
            :class="{ active: visibleDays.has(idx) }"
            @click="toggleMapDay(idx)"
          >
            第 {{ idx + 1 }} 天
          </button>
          <span class="map-hint">按天着色 · 点击标记定位当天行程</span>
        </div>
        <TripMap :points="mapPoints" height="380px" @select="focusMapPoint" />
      </section>

      <!-- ═══ 每日行程 ═══ -->
      <section class="section-block" v-if="parsedPlan.length">
        <div class="section-head">
          <div class="section-label">
            <span class="label-line" />
            <span class="label-text">Itinerary</span>
          </div>
          <h2 class="section-title">{{ t('page.dailyPlan') }}</h2>
        </div>

        <div class="day-timeline">
          <div class="day-line" />

          <div
            v-for="(day, idx) in parsedPlan"
            :key="idx"
            class="day-item"
            :style="{ '--di': idx }"
          >
            <div class="day-node">
              <span class="day-num">{{ idx + 1 }}</span>
            </div>

            <div class="day-card">
              <div class="day-header">
                <h3 class="day-label">第 {{ idx + 1 }} 天</h3>
                <span class="day-title" v-if="day.title">{{ day.title }}</span>
              </div>

              <!-- 冲突警告 -->
              <div class="conflict-warn" v-if="getDayConflicts(idx).length">
                <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                  <path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"/><line x1="12" y1="9" x2="12" y2="13"/><line x1="12" y1="17" x2="12.01" y2="17"/>
                </svg>
                <span>{{ getDayConflicts(idx).join('；') }}</span>
              </div>

              <div class="day-content" v-if="typeof day === 'object'">
                <!-- 景点列表 -->
                <div v-if="day.spots?.length" class="day-spots">
                  <div
                    v-for="(spot, si) in day.spots"
                    :key="si"
                    class="spot-row"
                    :data-map-key="`${idx}-${si}`"
                    :draggable="typeof spot === 'object'"
                    @dragstart="onDragStart($event, idx, si)"
                    @dragover.prevent="onDragOver($event, idx, si)"
                    @drop="onDrop($event, idx, si)"
                    @dragend="onDragEnd"
                    :class="{ 'drag-over': dragTarget?.dayIdx === idx && dragTarget?.spotIdx === si, 'map-active': highlightedSpot === `${idx}-${si}` }"
                  >
                    <template v-if="typeof spot === 'object'">
                      <!-- 拖拽手柄 -->
                      <div class="drag-handle" title="拖拽调整顺序">
                        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                          <circle cx="9" cy="6" r="1.5"/><circle cx="15" cy="6" r="1.5"/>
                          <circle cx="9" cy="12" r="1.5"/><circle cx="15" cy="12" r="1.5"/>
                          <circle cx="9" cy="18" r="1.5"/><circle cx="15" cy="18" r="1.5"/>
                        </svg>
                      </div>
                      <!-- 时间轴 -->
                      <div class="spot-timeline">
                        <span class="spot-arrival">{{ spot.arrival || '--:--' }}</span>
                        <div class="spot-line" />
                        <span class="spot-departure">{{ spot.departure || '--:--' }}</span>
                      </div>

                      <!-- 景点图片 -->
                      <div
                        v-if="spot.spot_id && getSpotImage(spot.spot_id)"
                        class="spot-thumb"
                        :style="{ backgroundImage: `url(${getSpotImage(spot.spot_id)})` }"
                        @click="router.push(`/spots/${spot.spot_id}`)"
                      />

                      <!-- 景点信息 -->
                      <div class="spot-info">
                        <span
                          class="spot-name"
                          :class="{ clickable: spot.spot_id }"
                          @click="spot.spot_id && router.push(`/spots/${spot.spot_id}`)"
                        >
                          {{ spot.spot_name || spot.name || '未知景点' }}
                        </span>
                        <p class="spot-note" v-if="spot.note">
                          <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                            <circle cx="12" cy="12" r="10"/><line x1="12" y1="16" x2="12" y2="12"/><line x1="12" y1="8" x2="12.01" y2="8"/>
                          </svg>
                          {{ spot.note }}
                        </p>
                        <p class="spot-meal" v-if="spot.meal_suggestions">
                          <span class="meal-icon">🍜</span>
                          {{ spot.meal_suggestions }}
                        </p>
                      </div>

                      <!-- 操作按钮 -->
                      <div class="spot-actions">
                        <button class="spot-action-btn" title="替换景点" @click.stop="openReplaceDialog(idx, si)">
                          <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                            <path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/><path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/>
                          </svg>
                        </button>
                        <button class="spot-action-btn danger" title="移除景点" @click.stop="removeSpot(idx, si)">
                          <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                            <line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/>
                          </svg>
                        </button>
                      </div>
                    </template>
                    <template v-else>
                      <div class="spot-info">
                        <span class="spot-name">{{ spot }}</span>
                      </div>
                    </template>
                  </div>
                </div>

                <!-- 住宿区域 -->
                <div class="day-accommodation" v-if="day.accommodation_area">
                  <span class="accom-icon">🏨</span>
                  <span class="accom-label">住宿</span>
                  <span class="accom-value">{{ day.accommodation_area }}</span>
                </div>
              </div>

              <p v-else class="day-text">{{ day }}</p>
            </div>
          </div>
        </div>
      </section>

      <!-- ═══ 预算详情 ═══ -->
      <section class="section-block" v-if="parsedBudget">
        <div class="section-head">
          <div class="section-label">
            <span class="label-line" />
            <span class="label-text">Budget</span>
          </div>
          <h2 class="section-title">{{ t('page.budget') }}</h2>
        </div>

        <div class="budget-card">
          <div v-if="typeof parsedBudget === 'object' && !Array.isArray(parsedBudget)" class="budget-grid">
            <div v-for="(val, key) in parsedBudget" :key="key" class="budget-item">
              <span class="budget-key">{{ budgetLabels[key] || key }}</span>
              <template v-if="typeof val === 'object' && val !== null">
                <span class="budget-val">¥{{ (val.amount || 0).toLocaleString() }}</span>
                <span class="budget-percent" v-if="val.percent">{{ val.percent }}%</span>
                <span class="budget-tip" v-if="val.tip">{{ val.tip }}</span>
              </template>
              <template v-else>
                <span class="budget-val">¥{{ (val || 0).toLocaleString() }}</span>
              </template>
            </div>
          </div>
          <div v-else class="budget-text">{{ parsedBudget }}</div>
        </div>
      </section>

      <!-- ═══ 实际开销 ═══ -->
      <section class="section-block">
        <div class="section-head">
          <div class="section-label">
            <span class="label-line" />
            <span class="label-text">Expenses</span>
          </div>
          <h2 class="section-title">{{ t('page.expenses') }}</h2>
        </div>

        <!-- 预算对比总览 -->
        <div class="expense-overview">
          <div class="expense-stat">
            <span class="expense-stat-label">已花费</span>
            <span class="expense-stat-val spent">¥{{ totalSpent.toLocaleString() }}</span>
          </div>
          <div class="expense-stat" v-if="trip.budgetTotal">
            <span class="expense-stat-label">预算</span>
            <span class="expense-stat-val">¥{{ Number(trip.budgetTotal).toLocaleString() }}</span>
          </div>
          <div class="expense-stat" v-if="budgetDiff !== null">
            <span class="expense-stat-label">剩余</span>
            <span class="expense-stat-val" :class="budgetDiff >= 0 ? 'ok' : 'over'">
              ¥{{ Math.abs(budgetDiff).toLocaleString() }}
              {{ budgetDiff < 0 ? '超支' : '' }}
            </span>
          </div>
          <!-- 预算进度条 -->
          <div class="budget-bar" v-if="trip.budgetTotal">
            <div
              class="budget-bar-fill"
              :class="{ over: budgetDiff < 0 }"
              :style="{ width: Math.min(100, (totalSpent / Number(trip.budgetTotal)) * 100) + '%' }"
            />
          </div>
        </div>

        <!-- 按天消费列表 -->
        <div class="expense-days" v-if="expenses.length || parsedPlan.length">
          <div v-for="(_, idx) in parsedPlan" :key="idx" class="expense-day">
            <div class="expense-day-head">
              <span class="expense-day-label">第 {{ idx + 1 }} 天</span>
              <span class="expense-day-total" v-if="getDaySpent(idx) > 0">¥{{ getDaySpent(idx).toLocaleString() }}</span>
              <button class="expense-add-btn" @click="openExpenseDialog(idx)" title="记一笔">
                <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round">
                  <line x1="12" y1="5" x2="12" y2="19"/><line x1="5" y1="12" x2="19" y2="12"/>
                </svg>
                记一笔
              </button>
            </div>
            <div class="expense-items" v-if="getDayExpenses(idx).length">
              <div v-for="exp in getDayExpenses(idx)" :key="exp.id" class="expense-item">
                <span class="exp-icon">{{ expenseCategories[exp.category]?.icon || '📦' }}</span>
                <span class="exp-desc">{{ exp.description || expenseCategories[exp.category]?.label }}</span>
                <span class="exp-amount">¥{{ Number(exp.amount).toLocaleString() }}</span>
                <button class="exp-delete" @click="handleDeleteExpense(exp.id)" title="删除">
                  <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                    <line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/>
                  </svg>
                </button>
              </div>
            </div>
          </div>
        </div>

        <!-- 消费分类汇总 -->
        <div class="expense-summary" v-if="expenseSummary.length">
          <span class="summary-title">分类汇总</span>
          <div class="summary-grid">
            <div v-for="s in expenseSummary" :key="s.category" class="summary-item">
              <span class="summary-icon">{{ expenseCategories[s.category]?.icon || '📦' }}</span>
              <span class="summary-label">{{ expenseCategories[s.category]?.label || s.category }}</span>
              <span class="summary-val">¥{{ Number(s.total).toLocaleString() }}</span>
            </div>
          </div>
        </div>
      </section>

      <!-- ═══ 打包清单 ═══ -->
      <section class="section-block">
        <div class="section-head">
          <div class="section-label">
            <span class="label-line" />
            <span class="label-text">Packing</span>
          </div>
          <h2 class="section-title">{{ t('page.packing') }}</h2>
        </div>
        <PackingList
          :trip-id="tripId"
          :days="trip.days"
          :tags="tripTags"
          :weather="tripWeather"
        />
      </section>

      <!-- ═══ 版本历史 ═══ -->
      <section class="section-block" v-if="trip.parentTripId || tripVersions.length">
        <div class="section-head">
          <div class="section-label">
            <span class="label-line" />
            <span class="label-text">Versions</span>
          </div>
          <h2 class="section-title">{{ t('page.versions') }}</h2>
        </div>

        <div class="version-timeline" v-loading="versionsLoading">
          <div class="version-line" />

          <!-- 当前版本（本身就是调整版本的情况，显示父版本入口） -->
          <div v-if="trip.parentTripId" class="version-item">
            <div class="version-dot parent" />
            <div class="version-card" @click="viewVersion(trip.parentTripId)">
              <div class="version-header">
                <span class="version-badge parent">原始版本</span>
                <span class="version-time">{{ formatVersionTime(trip.createdAt) }}</span>
              </div>
              <p class="version-desc">点击查看调整前的原始行程</p>
            </div>
          </div>

          <!-- 当前版本 -->
          <div class="version-item current">
            <div class="version-dot current" />
            <div class="version-card current">
              <div class="version-header">
                <span class="version-badge current">当前版本</span>
                <span class="version-time">{{ formatVersionTime(trip.createdAt) }}</span>
              </div>
              <p class="version-title">{{ trip.title || t('page.unnamedTrip') }}</p>
              <p class="version-desc" v-if="trip.adjustInstruction">
                <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                  <polyline points="4 17 10 11 4 5"/><line x1="12" y1="19" x2="20" y2="19"/>
                </svg>
                {{ trip.adjustInstruction }}
              </p>
            </div>
          </div>

          <!-- 子版本（后续调整生成的版本） -->
          <div
            v-for="(v, idx) in tripVersions"
            :key="v.id"
            class="version-item"
          >
            <div class="version-dot child" />
            <div class="version-card" @click="viewVersion(v.id)">
              <div class="version-header">
                <span class="version-badge child">子版本 {{ idx + 1 }}</span>
                <span class="version-time">{{ formatVersionTime(v.createdAt) }}</span>
              </div>
              <p class="version-title">{{ v.title || '未命名行程' }}</p>
              <p class="version-desc" v-if="v.adjustInstruction">
                <svg width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                  <polyline points="4 17 10 11 4 5"/><line x1="12" y1="19" x2="20" y2="19"/>
                </svg>
                {{ v.adjustInstruction }}
              </p>
            </div>
          </div>
        </div>
      </section>

      <!-- ═══ AI 调整面板 ═══ -->
      <Teleport to="body">
        <Transition name="panel">
          <div class="adjust-overlay" v-if="showAdjustDialog" @click.self="closePanel">
            <div class="adjust-panel">
              <!-- 面板头部 -->
              <div class="panel-header">
                <div class="panel-title">
                  <div class="panel-icon">
                    <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                      <path d="M12 2L2 7l10 5 10-5-10-5z"/><path d="M2 17l10 5 10-5"/><path d="M2 12l10 5 10-5"/>
                    </svg>
                  </div>
                  <div>
                    <h3>AI 行程调整</h3>
                    <p>告诉小理你想怎么改</p>
                  </div>
                </div>
                <button class="panel-close" @click="closePanel">
                  <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                    <line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/>
                  </svg>
                </button>
              </div>

              <!-- 快捷操作（始终显示，除非正在调整） -->
              <div class="quick-actions" v-if="!adjusting">
                <span class="qa-label">{{ adjustDone ? '继续调整' : '快捷调整' }}</span>
                <div class="qa-chips">
                  <button
                    v-for="qa in quickAdjusts"
                    :key="qa.text"
                    class="qa-chip"
                    @click="pickQuickAction(qa.text)"
                  >
                    <span class="qa-emoji">{{ qa.icon }}</span>
                    <span>{{ qa.label }}</span>
                  </button>
                </div>
              </div>

              <!-- 输入区（始终显示，除非正在调整） -->
              <div class="panel-input" v-if="!adjusting">
                <div class="input-box">
                  <textarea
                    v-model="adjustInstruction"
                    rows="4"
                    placeholder="例如：第二天的行程太满了，减少一个景点..."
                    @keydown.ctrl.enter="sendAdjust"
                  />
                  <button
                    class="send-btn"
                    :disabled="!adjustInstruction.trim()"
                    @click="sendAdjust"
                    title="发送 (Ctrl+Enter)"
                  >
                    <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round">
                      <line x1="22" y1="2" x2="11" y2="13"/><polygon points="22 2 15 22 11 13 2 9 22 2"/>
                    </svg>
                  </button>
                </div>
                <span class="input-hint">Ctrl + Enter 发送 · {{ adjustDone ? '可连续调整，多次对话' : '描述你想要的修改' }}</span>
              </div>

              <!-- 流式响应区 -->
              <div class="panel-response" v-if="adjusting || adjustDone">
                <!-- 用户请求 -->
                <div class="msg msg-user">
                  <div class="msg-avatar msg-avatar-user">你</div>
                  <div class="msg-bubble msg-bubble-user">{{ adjustInstruction }}</div>
                </div>

                <!-- AI 响应 -->
                <div class="msg msg-ai">
                  <div class="msg-avatar msg-avatar-ai">
                    <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                      <path d="M12 2L2 7l10 5 10-5-10-5z"/>
                    </svg>
                  </div>
                  <div class="msg-bubble msg-bubble-ai">
                    <!-- 实时流式内容 -->
                    <div v-if="adjusting && streamingText" class="ai-streaming-content">{{ streamingText }}<span class="cursor-blink">|</span></div>
                    <!-- 等待流开始时显示 loading -->
                    <div v-if="adjusting && !streamingText" class="ai-thinking">
                      <span class="thinking-dot" />
                      <span class="thinking-dot" />
                      <span class="thinking-dot" />
                    </div>
                    <!-- 完成状态 -->
                    <div v-if="adjustDone" class="ai-done">
                      <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                        <polyline points="20 6 9 17 4 12"/>
                      </svg>
                      <span>行程已调整完成，可继续输入新指令</span>
                    </div>
                  </div>
                </div>

                <!-- 进度条 -->
                <div class="stream-progress" v-if="adjusting">
                  <div class="progress-bar">
                    <div class="progress-fill" />
                  </div>
                  <div class="progress-footer">
                    <span class="progress-text">AI 正在重新规划行程...</span>
                    <button class="cancel-btn" @click="cancelAdjust">
                      <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round">
                        <line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/>
                      </svg>
                      取消
                    </button>
                  </div>
                </div>
              </div>

              <!-- 底部操作 -->
              <div class="panel-footer">
                <button class="btn-cancel" @click="closePanel">
                  {{ adjusting ? '关闭' : adjustDone ? '关闭' : '取消' }}
                </button>
                <button
                  v-if="!adjusting && !adjustDone"
                  class="btn-submit"
                  :disabled="!adjustInstruction.trim()"
                  @click="handleAdjust"
                >
                  <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                    <path d="M12 2L2 7l10 5 10-5-10-5z"/>
                  </svg>
                  开始调整
                </button>
                <button
                  v-if="adjusting"
                  class="btn-cancel"
                  @click="cancelAdjust"
                >
                  <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round">
                    <line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/>
                  </svg>
                  停止生成
                </button>
                <button
                  v-if="adjustDone"
                  class="btn-submit"
                  @click="closePanel"
                >
                  <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                    <polyline points="20 6 9 17 4 12"/>
                  </svg>
                  查看结果
                </button>
              </div>
            </div>
          </div>
        </Transition>
      </Teleport>

      <!-- ═══ 景点替换弹窗 ═══ -->
      <Teleport to="body">
        <Transition name="modal">
          <div class="modal-mask" v-if="showReplaceDialog" @click.self="closeReplaceDialog">
            <div class="replace-modal">
              <div class="modal-header">
                <h3>替换景点</h3>
                <button class="modal-close" @click="closeReplaceDialog">
                  <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                    <line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/>
                  </svg>
                </button>
              </div>
              <div class="replace-body">
                <div class="replace-search">
                  <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                    <circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/>
                  </svg>
                  <input
                    v-model="replaceKeyword"
                    placeholder="搜索景点名称..."
                    @input="searchReplaceSpots"
                  />
                </div>
                <div class="replace-results" v-if="replaceSpots.length">
                  <div
                    v-for="s in replaceSpots"
                    :key="s.id"
                    class="replace-item"
                    @click="confirmReplace(s)"
                  >
                    <div class="replace-item-img" v-if="parseImages(s.images).length" :style="{ backgroundImage: `url(${parseImages(s.images)[0]})` }" />
                    <div class="replace-item-info">
                      <span class="replace-item-name">{{ s.name }}</span>
                      <span class="replace-item-meta">{{ s.province }} {{ s.city }} · {{ s.ticketPrice === 0 ? '免费' : s.ticketPrice ? `¥${s.ticketPrice}` : '暂无' }}</span>
                    </div>
                    <span class="replace-item-rating" v-if="s.rating">★ {{ s.rating?.toFixed(1) }}</span>
                  </div>
                </div>
                <div class="replace-empty" v-else-if="replaceKeyword && !replaceLoading">
                  <p>未找到相关景点</p>
                </div>
              </div>
            </div>
          </div>
        </Transition>
      </Teleport>

      <!-- ═══ 记账弹窗 ═══ -->
      <Teleport to="body">
        <Transition name="modal">
          <div class="modal-mask" v-if="showExpenseDialog" @click.self="showExpenseDialog = false">
            <div class="expense-modal">
              <div class="modal-header">
                <h3>记一笔</h3>
                <button class="modal-close" @click="showExpenseDialog = false">
                  <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round">
                    <line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/>
                  </svg>
                </button>
              </div>
              <div class="expense-modal-body">
                <!-- 分类选择 -->
                <div class="exp-form-group">
                  <label>消费类别</label>
                  <div class="exp-cat-grid">
                    <div
                      v-for="(cat, key) in expenseCategories"
                      :key="key"
                      class="exp-cat-item"
                      :class="{ active: expenseForm.category === key }"
                      @click="expenseForm.category = key"
                    >
                      <span class="exp-cat-icon">{{ cat.icon }}</span>
                      <span class="exp-cat-label">{{ cat.label }}</span>
                    </div>
                  </div>
                </div>
                <!-- 金额 -->
                <div class="exp-form-group">
                  <label>金额（元）</label>
                  <input
                    type="number"
                    v-model.number="expenseForm.amount"
                    placeholder="0"
                    min="0"
                    step="0.01"
                    class="exp-input"
                  />
                </div>
                <!-- 备注 -->
                <div class="exp-form-group">
                  <label>备注</label>
                  <input
                    type="text"
                    v-model="expenseForm.description"
                    placeholder="例如：午餐、打车去景区..."
                    class="exp-input"
                  />
                </div>
              </div>
              <div class="modal-footer">
                <button class="btn-cancel" @click="showExpenseDialog = false">取消</button>
                <button class="btn-submit" @click="handleAddExpense">确认记账</button>
              </div>
            </div>
          </div>
        </Transition>
      </Teleport>
    </template>

    <template v-else-if="!loading">
      <div class="detail-empty">
        <h2>{{ t('page.notFound') }}</h2>
        <p>这条行程可能已经失效，去行程列表看看吧。</p>
        <button class="empty-back-btn" @click="router.push('/trips')">返回行程列表</button>
      </div>
    </template>

    <!-- 位置感知通知 -->
    <LocationNotification :nearby-spots="nearbySpots" />
  </div>
</template>

<script setup>
import { useI18n } from 'vue-i18n'
import { ref, reactive, computed, onMounted, watch, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getTripDetail, updateTrip, deleteTrip, checkPdfExport } from '@tourist/api/trip'
import { getSpotDetail, searchSpots } from '@tourist/api/spot'
import { addExpense, getExpenses, getExpenseSummary, deleteExpense } from '@tourist/api/expense'
import { getTripVersions } from '@tourist/api/session'
import PackingList from '../components/PackingList.vue'
import LocationNotification from '../components/LocationNotification.vue'
import TripMap from '../components/TripMap.vue'
import { useLocation } from '../utils/location'
import { streamRequest } from '../utils/sse'
import { useUserStore } from '../stores/user'
import { ElMessage, ElMessageBox } from 'element-plus'
const { t } = useI18n()

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const tripId = computed(() => route.params.id)

// 位置感知服务
const { 当前位置, findNearbySpots } = useLocation()

const trip = ref(null)
const loading = ref(false)
const exportArea = ref(null)
const exporting = ref(false)
const spotImagesMap = reactive({}) // spot_id -> images[]
const spotCoordsMap = reactive({}) // spot_id -> { lat, lng }（来自 Spot.latitude/longitude）

// --- 地图 ---
const dayColors = ['#D4856A', '#2A9D8F', '#7B68EE', '#E9A23B', '#4A90D9', '#C8553D', '#5A8F6A', '#B565A7']
const visibleDays = ref(new Set())
const highlightedSpot = ref('')
const showAdjustDialog = ref(false)
const adjustInstruction = ref('')
const adjusting = ref(false)
const adjustDone = ref(false)
const streamingText = ref('')  // 流式实时文本
let cancelStream = null // 存储取消函数

// --- 版本历史 ---
const tripVersions = ref([])
const versionsLoading = ref(false)

// --- 位置感知 ---
const nearbySpots = ref([])

// --- 拖拽状态 ---
const dragSource = ref(null) // { dayIdx, spotIdx }
const dragTarget = ref(null)

// --- 景点替换 ---
const showReplaceDialog = ref(false)
const replaceKeyword = ref('')
const replaceSpots = ref([])
const replaceLoading = ref(false)
const replaceTarget = ref(null) // { dayIdx, spotIdx }
let replaceTimer = null

// --- 记账 ---
const expenses = ref([])
const expenseSummary = ref([])
const showExpenseDialog = ref(false)
const expenseForm = reactive({ dayIndex: 1, category: 'food', amount: 0, description: '' })
const expenseCategories = {
  transport: { label: '交通', icon: '🚗' },
  food: { label: '餐饮', icon: '🍜' },
  tickets: { label: '门票', icon: '🎫' },
  accommodation: { label: '住宿', icon: '🏨' },
  shopping: { label: '购物', icon: '🛍️' },
  other: { label: '其他', icon: '📦' }
}

// 快捷调整建议
const quickAdjusts = [
  { icon: '🎯', label: '减少景点', text: '行程太满了，每天减少1-2个景点，留出更多自由时间' },
  { icon: '🍜', label: '加美食', text: '每个城市推荐2-3家当地特色餐厅，加入行程中' },
  { icon: '💰', label: '省预算', text: '帮我优化预算，找一些免费或低价的替代方案' },
  { icon: '🏨', label: '换住宿', text: '推荐性价比更高的住宿，预算控制在每晚300元以内' },
  { icon: '🚗', label: '优交通', text: '优化交通路线，减少路上时间，选择最便捷的出行方式' },
  { icon: '📸', label: '加打卡', text: '每个目的地增加1-2个网红打卡点，适合拍照发朋友圈' },
]

// 解析 JSON 字符串为对象
function parseJSON(val) {
  if (!val) return null
  if (typeof val === 'object') return val
  try {
    return JSON.parse(val)
  } catch {
    return null
  }
}

const parsedPlan = computed(() => {
  if (!trip.value?.planData) return []
  const data = parseJSON(trip.value.planData)
  if (!data) return []
  return Array.isArray(data) ? data : [data]
})

const parsedBudget = computed(() => {
  if (!trip.value?.budgetDetail) return null
  return parseJSON(trip.value.budgetDetail)
})

// 地图点位：按天着色，复用景点详情中的经纬度；未选中的天不显示
const mapPoints = computed(() => {
  const points = []
  parsedPlan.value.forEach((day, dayIdx) => {
    if (!visibleDays.value.has(dayIdx) || !day.spots?.length) return
    day.spots.forEach((spot, spotIdx) => {
      if (typeof spot !== 'object' || !spot.spot_id) return
      const coord = spotCoordsMap[spot.spot_id]
      if (!coord) return
      points.push({
        key: `${dayIdx}-${spotIdx}`,
        dayIdx,
        spotIdx,
        name: spot.spot_name || spot.name || '未知景点',
        lat: coord.lat,
        lng: coord.lng,
        color: dayColors[dayIdx % dayColors.length]
      })
    })
  })
  return points
})

function toggleMapDay(idx) {
  const next = new Set(visibleDays.value)
  if (next.has(idx)) {
    if (next.size > 1) next.delete(idx)
  } else {
    next.add(idx)
  }
  visibleDays.value = next
}

async function focusMapPoint(point) {
  highlightedSpot.value = point.key
  await nextTick()
  const el = document.querySelector(`[data-map-key="${point.key}"]`)
  if (el) el.scrollIntoView({ behavior: 'smooth', block: 'center' })
  setTimeout(() => {
    if (highlightedSpot.value === point.key) highlightedSpot.value = ''
  }, 3000)
}

// 从行程中提取所有景点标签
const tripTags = computed(() => {
  const tags = new Set()
  for (const day of parsedPlan.value) {
    if (day.spots?.length) {
      for (const spot of day.spots) {
        if (typeof spot === 'object' && spot.tags) {
          const t = typeof spot.tags === 'string' ? JSON.parse(spot.tags) : spot.tags
          if (Array.isArray(t)) t.forEach(tag => tags.add(tag))
        }
      }
    }
  }
  return [...tags]
})

// 行程天气数据
const tripWeather = computed(() => {
  if (!trip.value?.weatherData) return null
  return parseJSON(trip.value.weatherData)
})

// 预算中文标签映射
const budgetLabels = {
  accommodation: '住宿',
  transport: '交通',
  food: '餐饮',
  tickets: '门票',
  shopping: '购物',
  other: '其他'
}

// 加载行程数据
async function loadTripData() {
  loading.value = true
  try {
    const res = await getTripDetail(tripId.value)
    trip.value = res.data
    visibleDays.value = new Set(parsedPlan.value.map((_, i) => i))
    loadSpotImages()
    loadExpenses()
    loadVersions()
  } catch (e) {
    // 忽略
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadTripData()
  // 监听位置变化，检测附近景点
  watch(当前位置, async (pos) => {
    if (!pos || !parsedPlan.value?.length) return
    // 收集行程中所有景点的坐标
    const spotIds = []
    for (const day of parsedPlan.value) {
      if (day.spots?.length) {
        for (const spot of day.spots) {
          if (typeof spot === 'object' && spot.spot_id) {
            spotIds.push(spot.spot_id)
          }
        }
      }
    }
    if (!spotIds.length) return
    // 批量获取景点详情（含坐标）
    const spotsWithCoords = []
    for (const id of spotIds) {
      try {
        const res = await getSpotDetail(id)
        const spot = res.data
        if (spot?.latitude != null && spot?.longitude != null) {
          spotsWithCoords.push({
            id: spot.id,
            name: spot.name,
            lat: Number(spot.latitude),
            lng: Number(spot.longitude)
          })
        }
      } catch { /* 忽略 */ }
    }
    // 检测附近景点（500米范围内）
    nearbySpots.value = findNearbySpots(spotsWithCoords, 500)
  }, { immediate: true })
})

// 监听路由参数变化（同组件内导航到不同行程时重新加载）
watch(tripId, (newId, oldId) => {
  if (newId && newId !== oldId) {
    loadTripData()
  }
})

// 从 plan_data 中提取 spot_id，批量加载景点图片
async function loadSpotImages() {
  if (!parsedPlan.value?.length) return
  const spotIds = new Set()
  for (const day of parsedPlan.value) {
    if (day.spots?.length) {
      for (const spot of day.spots) {
        if (typeof spot === 'object' && spot.spot_id) {
          spotIds.add(spot.spot_id)
        }
      }
    }
  }
  // 并发加载所有景点图片
  const promises = [...spotIds].map(async (id) => {
    if (spotImagesMap[id]) return // 已加载
    try {
      const res = await getSpotDetail(id)
      const images = res.data?.images
      if (images?.length) {
        spotImagesMap[id] = Array.isArray(images) ? images : JSON.parse(images)
      }
      // 复用已有经纬度字段（后端返回 latitude/longitude）
      const lat = res.data?.latitude
      const lng = res.data?.longitude
      if (lat != null && lng != null) {
        spotCoordsMap[id] = { lat: Number(lat), lng: Number(lng) }
      }
    } catch {
      // 忽略单个失败
    }
  })
  await Promise.allSettled(promises)
}

// 获取景点图片
function getSpotImage(spotId) {
  return spotImagesMap[spotId]?.[0] || ''
}

function closePanel() {
  if (adjusting.value && cancelStream) {
    cancelStream()
  }
  showAdjustDialog.value = false
  adjustDone.value = false
  adjustInstruction.value = ''
  adjusting.value = false
  streamingText.value = ''
  cancelStream = null
}

function cancelAdjust() {
  if (cancelStream) {
    cancelStream()
    cancelStream = null
  }
  adjusting.value = false
  ElMessage.info('已取消调整')
}

function startNewRound() {
  // 重置状态，准备下一轮调整
  adjustDone.value = false
  adjusting.value = false
  streamingText.value = ''
  adjustInstruction.value = ''
  cancelStream = null
}

function pickQuickAction(text) {
  if (adjustDone.value) startNewRound()
  adjustInstruction.value = text
}

function sendAdjust() {
  if (adjustDone.value) startNewRound()
  handleAdjust()
}

function handleAdjust() {
  if (!adjustInstruction.value.trim()) {
    ElMessage.warning('请输入调整内容')
    return
  }
  adjusting.value = true
  adjustDone.value = false
  streamingText.value = ''

  cancelStream = streamRequest(
    `/api/trips/${tripId.value}/adjust`,
    { instruction: adjustInstruction.value },
    {
      token: userStore.token,
      // 实时接收流式文本片段
      onChunk: (text) => {
        streamingText.value += text
      },
      // 接收结构化的事件（状态/结果/错误）
      onMessage: (data) => {
        try {
          const parsed = JSON.parse(data)

          // 错误响应
          if (parsed.type === 'error' || parsed.error) {
            const errMsg = parsed.message || parsed.error || '未知错误'
            ElMessage.error(errMsg)
            adjusting.value = false
            cancelStream = null
            return
          }

          // 完成结果
          if (parsed.type === 'result' && parsed.status === 'success') {
            // 如果返回了新的 tripId（版本链模式），跳转到新版本页面
            // 注意：parsed.tripId 是数字，tripId.value 是字符串，需用 String 比较
            if (parsed.tripId && String(parsed.tripId) !== String(tripId.value)) {
              adjusting.value = false
              adjustDone.value = true
              cancelStream = null
              ElMessage.success('行程已调整，正在跳转到新版本...')
              router.push(`/trips/${parsed.tripId}`)
              return
            }
            // 兼容旧的原地更新模式
            if (parsed.planData) {
              trip.value.planData = typeof parsed.planData === 'string'
                ? parsed.planData
                : JSON.stringify(parsed.planData)
            }
            if (parsed.budgetDetail) {
              trip.value.budgetDetail = typeof parsed.budgetDetail === 'string'
                ? parsed.budgetDetail
                : JSON.stringify(parsed.budgetDetail)
            }
            if (parsed.title) {
              trip.value.title = parsed.title
            }
            if (parsed.startDate) {
              trip.value.startDate = parsed.startDate
            }
            adjusting.value = false
            adjustDone.value = true
            cancelStream = null
            // 加载新行程中景点的图片
            loadSpotImages()
            ElMessage.success('行程已调整')
          }
        } catch {
          // 忽略非 JSON 数据
        }
      },
      onDone: () => {
        if (adjusting.value) {
          adjusting.value = false
          adjustDone.value = true
          cancelStream = null
        }
      },
      onError: () => {
        adjusting.value = false
        cancelStream = null
        ElMessage.error('调整失败')
      }
    }
  )
}

async function toggleStatus() {
  if (!trip.value) return
  const newStatus = trip.value.status === 'PUBLISHED' ? 'DRAFT' : 'PUBLISHED'
  try {
    await updateTrip(tripId.value, { status: newStatus })
    trip.value.status = newStatus
    ElMessage.success(newStatus === 'PUBLISHED' ? '行程已发布' : '已切换为草稿')
  } catch (e) {
    ElMessage.error('操作失败')
  }
}

async function handleDelete() {
  try {
    await ElMessageBox.confirm('确定删除这个行程吗？', '确认删除', { type: 'warning' })
    await deleteTrip(tripId.value)
    ElMessage.success('已删除')
    router.push('/trips')
  } catch (e) {
    // 忽略
  }
}

// --- 拖拽排序 ---
function onDragStart(e, dayIdx, spotIdx) {
  dragSource.value = { dayIdx, spotIdx }
  e.dataTransfer.effectAllowed = 'move'
  e.target.closest('.spot-row')?.classList.add('dragging')
}

function onDragOver(e, dayIdx, spotIdx) {
  dragTarget.value = { dayIdx, spotIdx }
}

function onDrop(e, dayIdx, spotIdx) {
  e.preventDefault()
  if (!dragSource.value) return
  const src = dragSource.value
  // 只支持同一天内拖拽
  if (src.dayIdx !== dayIdx) return
  const plan = parsedPlan.value
  const spots = plan[dayIdx]?.spots
  if (!spots) return
  // 交换位置
  const [moved] = spots.splice(src.spotIdx, 1)
  spots.splice(spotIdx, 0, moved)
  // 保存
  savePlan()
  dragSource.value = null
  dragTarget.value = null
}

function onDragEnd(event) {
  event.target.closest('.spot-row')?.classList.remove('dragging')
  dragSource.value = null
  dragTarget.value = null
}

// --- 景点替换 ---
function openReplaceDialog(dayIdx, spotIdx) {
  replaceTarget.value = { dayIdx, spotIdx }
  replaceKeyword.value = ''
  replaceSpots.value = []
  showReplaceDialog.value = true
}

function closeReplaceDialog() {
  showReplaceDialog.value = false
  replaceTarget.value = null
  replaceKeyword.value = ''
  replaceSpots.value = []
}

async function searchReplaceSpots() {
  if (replaceTimer) clearTimeout(replaceTimer)
  if (!replaceKeyword.value.trim()) {
    replaceSpots.value = []
    return
  }
  replaceTimer = setTimeout(async () => {
    replaceLoading.value = true
    try {
      const res = await searchSpots({ keyword: replaceKeyword.value, pageSize: 8 })
      replaceSpots.value = res.data?.rows || []
    } catch {
      replaceSpots.value = []
    } finally {
      replaceLoading.value = false
    }
  }, 300)
}

async function confirmReplace(newSpot) {
  if (!replaceTarget.value) return
  const { dayIdx, spotIdx } = replaceTarget.value
  const plan = parsedPlan.value
  const spot = plan[dayIdx]?.spots?.[spotIdx]
  if (!spot) return
  // 替换景点信息
  spot.spot_id = newSpot.id
  spot.spot_name = newSpot.name
  await savePlan()
  closeReplaceDialog()
  // 加载新图片
  const imgs = parseImages(newSpot.images)
  if (imgs.length) {
    spotImagesMap[newSpot.id] = imgs
  }
  ElMessage.success('景点已替换')
}

// --- 移除景点 ---
async function removeSpot(dayIdx, spotIdx) {
  try {
    await ElMessageBox.confirm('确定移除这个景点吗？', '提示', { type: 'warning' })
    const plan = parsedPlan.value
    plan[dayIdx]?.spots?.splice(spotIdx, 1)
    await savePlan()
    ElMessage.success('已移除')
  } catch {
    // 取消
  }
}

// --- 保存行程计划 ---
async function savePlan() {
  try {
    const newPlanData = JSON.stringify(parsedPlan.value)
    await updateTrip(tripId.value, { planData: newPlanData })
    // 同步本地状态，确保 computed 属性能反映最新数据
    trip.value.planData = newPlanData
    // 重新加载新景点的图片
    loadSpotImages()
  } catch {
    ElMessage.error('保存失败')
  }
}

// --- 冲突检测 ---
function getDayConflicts(dayIdx) {
  const plan = parsedPlan.value
  const day = plan[dayIdx]
  if (!day?.spots?.length) return []
  const conflicts = []
  const spotCount = day.spots.filter(s => typeof s === 'object').length
  if (spotCount > 5) {
    conflicts.push(`当天安排了 ${spotCount} 个景点，行程较满`)
  }
  // 检查时间重叠
  const timeSpots = day.spots.filter(s => typeof s === 'object' && s.arrival && s.departure)
  for (let i = 0; i < timeSpots.length - 1; i++) {
    if (timeSpots[i].departure > timeSpots[i + 1].arrival) {
      conflicts.push(`${timeSpots[i].spot_name} 与 ${timeSpots[i + 1].spot_name} 时间重叠`)
    }
  }
  return conflicts
}

function parseImages(images) {
  if (!images) return []
  if (Array.isArray(images)) return images
  try { return JSON.parse(images) } catch { return [] }
}

// --- 记账功能 ---
async function loadExpenses() {
  try {
    const [listRes, summaryRes] = await Promise.all([
      getExpenses(tripId.value),
      getExpenseSummary(tripId.value)
    ])
    expenses.value = listRes.data || []
    expenseSummary.value = summaryRes.data || []
  } catch (_) { /* 忽略 */ }
}

function openExpenseDialog(dayIdx) {
  expenseForm.dayIndex = dayIdx + 1
  expenseForm.category = 'food'
  expenseForm.amount = 0
  expenseForm.description = ''
  showExpenseDialog.value = true
}

async function handleAddExpense() {
  if (!expenseForm.amount || expenseForm.amount <= 0) {
    ElMessage.warning('请输入金额')
    return
  }
  try {
    await addExpense(tripId.value, { ...expenseForm, amount: Number(expenseForm.amount) })
    ElMessage.success('记账成功')
    showExpenseDialog.value = false
    loadExpenses()
  } catch {
    ElMessage.error('记账失败')
  }
}

async function handleDeleteExpense(id) {
  try {
    await deleteExpense(id)
    ElMessage.success('已删除')
    loadExpenses()
  } catch { /* 忽略 */ }
}

const totalSpent = computed(() => {
  return expenses.value.reduce((sum, e) => sum + Number(e.amount), 0)
})

const budgetDiff = computed(() => {
  if (!trip.value?.budgetTotal) return null
  return Number(trip.value.budgetTotal) - totalSpent.value
})

function getDayExpenses(dayIdx) {
  return expenses.value.filter(e => e.dayIndex === dayIdx + 1)
}

function getDaySpent(dayIdx) {
  return getDayExpenses(dayIdx).reduce((sum, e) => sum + Number(e.amount), 0)
}

// --- 紧急调整 ---
function openEmergencyAdjust() {
  const options = [
    { label: '🌧️ 遇到雨天，需要室内方案', text: '现在遇到雨天，请帮我调整今天的行程，推荐附近适合雨天的室内场所，并调整后续计划' },
    { label: '🤒 身体不适，需要轻松行程', text: '我身体不太舒服，请帮我把今天的行程改轻松一些，减少步行量，保留最精华的景点' },
    { label: '⏰ 时间不够，需要精简', text: '时间不够了，请帮我精简今天的行程，只保留最值得去的景点，优化路线减少路上时间' },
  ]
  ElMessageBox({
    title: '紧急行程调整',
    message: '选择你遇到的情况，AI 会立即帮你重新规划',
    showCancelButton: true,
    confirmButtonText: '取消',
    distinguishCancelAndClose: true,
    customStyle: { maxWidth: '400px' },
    // 使用 dangerouslyUseHTMLString 来渲染按钮
    dangerouslyUseHTMLString: true,
    message: `<div class="emergency-options">
      ${options.map((o, i) => `<button class="emergency-option" data-idx="${i}">${o.label}</button>`).join('')}
    </div>`,
  }).catch(() => {
    // ignore
  })
  // 通过 DOM 事件委托处理选项点击
  setTimeout(() => {
    const container = document.querySelector('.emergency-options')
    if (container) {
      container.addEventListener('click', (e) => {
        const btn = e.target.closest('.emergency-option')
        if (!btn) return
        const idx = Number(btn.dataset.idx)
        const opt = options[idx]
        if (opt) {
          // 关闭弹窗
          document.querySelector('.el-message-box__headerbtn')?.click()
          // 打开 AI 调整面板并填入指令
          adjustInstruction.value = opt.text
          showAdjustDialog.value = true
        }
      })
    }
  }, 100)
}

// --- 版本历史 ---
async function loadVersions() {
  versionsLoading.value = true
  try {
    const res = await getTripVersions(tripId.value)
    tripVersions.value = res.data || []
  } catch {
    tripVersions.value = []
  } finally {
    versionsLoading.value = false
  }
}

function viewVersion(versionId) {
  if (versionId == tripId.value) return
  router.push(`/trips/${versionId}`)
}

function formatVersionTime(dateStr) {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  const now = new Date()
  const diff = now - d
  if (diff < 60000) return '刚刚'
  if (diff < 3600000) return Math.floor(diff / 60000) + '分钟前'
  if (diff < 86400000) return Math.floor(diff / 3600000) + '小时前'
  return d.toLocaleDateString('zh-CN', { month: 'short', day: 'numeric', hour: '2-digit', minute: '2-digit' })
}

// --- B-3：行程导出（分享图免费，PDF 为会员权益） ---
async function captureTrip() {
  const el = exportArea.value
  if (!el) throw new Error('行程内容尚未加载完成')
  const { default: html2canvas } = await import('html2canvas')
  return html2canvas(el, {
    backgroundColor: '#F7F5F2',
    scale: 2,
    useCORS: true,
    logging: false,
    windowWidth: el.scrollWidth
  })
}

function tripFileName() {
  return `${trip.value?.title || '我的行程'}-${trip.value?.startDate || '行程'}`
}

async function exportImage() {
  if (exporting.value) return
  exporting.value = true
  try {
    const canvas = await captureTrip()
    const link = document.createElement('a')
    link.download = `${tripFileName()}-分享图.png`
    link.href = canvas.toDataURL('image/png')
    link.click()
    ElMessage.success('分享图已保存')
  } catch (e) {
    ElMessage.error('导出失败：' + (e.message || '未知错误'))
  } finally {
    exporting.value = false
  }
}

async function exportPdf() {
  if (exporting.value) return
  exporting.value = true
  try {
    // 会员权益校验：免费用户无 pdf_export，接口返回明确提示
    await checkPdfExport(tripId.value)
    const canvas = await captureTrip()
    const image = canvas.toDataURL('image/png')
    const { jsPDF } = await import('jspdf')
    const pdf = new jsPDF({ orientation: 'portrait', unit: 'pt', format: 'a4' })
    const pageWidth = pdf.internal.pageSize.getWidth()
    const pageHeight = pdf.internal.pageSize.getHeight()
    const imageHeight = canvas.height * pageWidth / canvas.width
    let offset = 0
    while (offset < imageHeight) {
      if (offset > 0) pdf.addPage()
      pdf.addImage(image, 'PNG', 0, -offset, pageWidth, imageHeight)
      offset += pageHeight
    }
    pdf.save(`${tripFileName()}-行程.pdf`)
    ElMessage.success('PDF 已导出（含每日安排与地图）')
  } catch (e) {
    // 拦截器已弹出会员提示
  } finally {
    exporting.value = false
  }
}
</script>

<style scoped>
@import url('https://fonts.googleapis.com/css2?family=Fraunces:ital,opsz,wght@0,9..144,300;0,9..144,500;0,9..144,700;1,9..144,400&family=DM+Sans:wght@300;400;500;600&family=Noto+Serif+SC:wght@400;600;700&display=swap');

.trip-detail {
  --c-bg: #F7F5F2;
  --c-surface: #FFFFFF;
  --c-text: #1A1614;
  --c-text2: #5A5550;
  --c-text3: #9A9590;
  --c-accent: #D4856A;
  --c-accent2: #E8A87C;
  --c-green: #5A8F6A;
  --c-red: #C8553D;
  --c-border: rgba(13, 11, 9, 0.06);

  --font-display: 'Fraunces', 'Noto Serif SC', Georgia, serif;
  --font-body: 'DM Sans', 'Noto Serif SC', -apple-system, sans-serif;

  --radius: 18px;
  --radius-sm: 12px;
  --radius-pill: 100px;

  max-width: 1200px;
  margin: 0 auto;
  padding: 0 24px 80px;
  font-family: var(--font-body);
  background: var(--c-bg);
  min-height: 100vh;
}

/* ═══ 页头 ═══ */
.detail-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 32px;
  margin-bottom: 32px;
}

.back-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 500;
  color: var(--c-text3);
  background: none;
  border: none;
  cursor: pointer;
  transition: color 0.2s;
  padding: 0;
}

.back-btn:hover {
  color: var(--c-text);
}

.head-actions {
  display: flex;
  gap: 10px;
}

.action-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-family: var(--font-body);
  font-size: 13px;
  font-weight: 600;
  color: var(--c-text2);
  background: var(--c-surface);
  border: 1.5px solid var(--c-border);
  padding: 9px 18px;
  border-radius: var(--radius-pill);
  cursor: pointer;
  transition: all 0.25s;
}

.action-btn:hover {
  border-color: rgba(212, 133, 106, 0.3);
  color: var(--c-accent);
  transform: translateY(-1px);
  box-shadow: 0 3px 12px rgba(0, 0, 0, 0.04);
}

.action-btn.danger:hover {
  border-color: rgba(200, 85, 61, 0.3);
  color: var(--c-red);
}

.emergency-btn {
  border-color: rgba(242, 143, 59, 0.3);
  color: #D4856A;
  background: rgba(242, 143, 59, 0.05);
}

.emergency-btn:hover {
  border-color: rgba(242, 143, 59, 0.5);
  background: rgba(242, 143, 59, 0.1);
}

/* ═══ 概览卡 ═══ */
.overview-card {
  background: var(--c-surface);
  border-radius: var(--radius);
  padding: 36px 40px;
  margin-bottom: 48px;
  border: 1px solid var(--c-border);
  box-shadow: 0 2px 12px rgba(13, 11, 9, 0.03);
}

.trip-status {
  display: inline-block;
  font-family: var(--font-body);
  font-size: 11px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.1em;
  padding: 4px 12px;
  border-radius: var(--radius-pill);
  margin-bottom: 14px;
}

.trip-status.PUBLISHED {
  color: var(--c-green);
  background: rgba(90, 143, 106, 0.1);
}

.trip-status.DRAFT {
  color: var(--c-text3);
  background: rgba(13, 11, 9, 0.04);
}

.status-row {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 14px;
}

.status-row .trip-status {
  margin-bottom: 0;
}

.status-toggle {
  font-family: var(--font-body);
  font-size: 12px;
  font-weight: 500;
  color: var(--c-accent);
  background: none;
  border: 1px solid var(--c-accent);
  padding: 4px 12px;
  border-radius: var(--radius-pill);
  cursor: pointer;
  transition: all 0.2s;
}

.status-toggle:hover {
  background: var(--c-accent);
  color: #fff;
}

.trip-title {
  font-family: var(--font-display);
  font-size: clamp(26px, 4vw, 36px);
  font-weight: 500;
  color: var(--c-text);
  margin-bottom: 28px;
  line-height: 1.25;
}

.overview-stats {
  display: flex;
  align-items: center;
  gap: 28px;
}

.stat-item {
  text-align: center;
}

.stat-label {
  display: block;
  font-family: var(--font-body);
  font-size: 11px;
  font-weight: 600;
  color: var(--c-text3);
  text-transform: uppercase;
  letter-spacing: 0.1em;
  margin-bottom: 6px;
}

.stat-value {
  font-family: var(--font-display);
  font-size: 22px;
  font-weight: 500;
  color: var(--c-text);
}

.stat-value.accent {
  color: var(--c-accent);
}

.stat-value small {
  font-size: 14px;
  font-weight: 400;
  color: var(--c-text3);
}

.stat-divider {
  width: 1px;
  height: 40px;
  background: var(--c-border);
}

/* ═══ 区块通用 ═══ */
.section-block {
  margin-bottom: 48px;
}

.section-head {
  margin-bottom: 28px;
}

.section-label {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}

.label-line {
  width: 28px;
  height: 2px;
  background: var(--c-accent);
  border-radius: 1px;
}

.label-text {
  font-family: var(--font-body);
  font-size: 12px;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.18em;
  color: var(--c-accent);
}

.section-title {
  font-family: var(--font-display);
  font-size: clamp(24px, 3.5vw, 32px);
  font-weight: 500;
  color: var(--c-text);
  line-height: 1.2;
}

/* ═══ 每日行程时间线 ═══ */
.day-timeline {
  position: relative;
  padding-left: 56px;
}

.day-line {
  position: absolute;
  left: 20px;
  top: 0;
  bottom: 0;
  width: 2px;
  background: linear-gradient(to bottom, var(--c-accent), var(--c-border));
}

.day-item {
  position: relative;
  margin-bottom: 20px;
  animation: dayIn 0.5s cubic-bezier(0.16, 1, 0.3, 1) both;
  animation-delay: calc(0.15s + var(--di, 0) * 0.08s);
}

@keyframes dayIn {
  from {
    opacity: 0;
    transform: translateX(-16px);
  }
  to {
    opacity: 1;
    transform: translateX(0);
  }
}

.day-node {
  position: absolute;
  left: -44px;
  top: 18px;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: var(--c-accent);
  display: flex;
  align-items: center;
  justify-content: center;
  border: 3px solid var(--c-bg);
  box-shadow: 0 0 0 2px var(--c-accent);
  z-index: 2;
}

.day-num {
  font-family: var(--font-display);
  font-size: 12px;
  font-weight: 700;
  color: #fff;
}

.day-card {
  background: var(--c-surface);
  border-radius: var(--radius);
  padding: 24px 28px;
  border: 1px solid var(--c-border);
  transition: all 0.3s;
}

.day-card:hover {
  box-shadow: 0 4px 16px rgba(13, 11, 9, 0.05);
  border-color: rgba(212, 133, 106, 0.15);
}

.day-header {
  display: flex;
  align-items: baseline;
  gap: 12px;
  margin-bottom: 18px;
}

.day-label {
  font-family: var(--font-display);
  font-size: 18px;
  font-weight: 600;
  color: var(--c-text);
  flex-shrink: 0;
}

.day-title {
  font-family: var(--font-body);
  font-size: 16px;
  font-weight: 600;
  color: var(--c-accent);
}

.day-spots {
  display: flex;
  flex-direction: column;
  gap: 0;
}

/* 景点行 */
.spot-row {
  display: flex;
  gap: 18px;
  padding: 14px 0;
  border-bottom: 1px solid var(--c-border);
}

.spot-row:last-child {
  border-bottom: none;
}

/* 时间轴 */
.spot-timeline {
  display: flex;
  flex-direction: column;
  align-items: center;
  flex-shrink: 0;
  width: 52px;
  gap: 4px;
}

.spot-arrival {
  font-family: var(--font-body);
  font-size: 13px;
  font-weight: 600;
  color: var(--c-text);
}

.spot-line {
  width: 2px;
  flex: 1;
  min-height: 20px;
  background: linear-gradient(to bottom, var(--c-accent), rgba(212, 133, 106, 0.2));
  border-radius: 1px;
}

.spot-departure {
  font-family: var(--font-body);
  font-size: 12px;
  color: var(--c-text3);
}

/* 景点缩略图 */
.spot-thumb {
  width: 64px;
  height: 64px;
  border-radius: 12px;
  background-color: #2a2520;
  background-size: cover;
  background-position: center;
  flex-shrink: 0;
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.16, 1, 0.3, 1);
}

.spot-thumb:hover {
  transform: scale(1.08);
  box-shadow: 0 4px 12px rgba(13, 11, 9, 0.15);
}

/* 景点信息 */
.spot-info {
  flex: 1;
  min-width: 0;
}

.spot-name {
  display: block;
  font-family: var(--font-body);
  font-size: 15px;
  font-weight: 600;
  color: var(--c-text);
  margin-bottom: 4px;
}

.spot-name.clickable {
  cursor: pointer;
  transition: color 0.2s;
}

.spot-name.clickable:hover {
  color: var(--c-accent);
}

.spot-note {
  display: flex;
  align-items: flex-start;
  gap: 5px;
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--c-text2);
  line-height: 1.5;
  margin: 6px 0 0;
}

.spot-note svg {
  flex-shrink: 0;
  margin-top: 2px;
  color: var(--c-text3);
}

.spot-meal {
  display: flex;
  align-items: flex-start;
  gap: 5px;
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--c-text2);
  margin: 6px 0 0;
  padding: 6px 10px;
  background: rgba(212, 133, 106, 0.05);
  border-radius: 8px;
}

.meal-icon {
  flex-shrink: 0;
  font-size: 13px;
}

/* 住宿区域 */
.day-accommodation {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 16px;
  padding: 12px 14px;
  background: var(--c-bg);
  border-radius: var(--radius-sm);
  border: 1px dashed rgba(13, 11, 9, 0.1);
}

.accom-icon {
  font-size: 16px;
  flex-shrink: 0;
}

.accom-label {
  font-family: var(--font-body);
  font-size: 11px;
  font-weight: 600;
  color: var(--c-text3);
  text-transform: uppercase;
  letter-spacing: 0.08em;
}

.accom-value {
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 500;
  color: var(--c-text);
}

.day-text {
  font-family: var(--font-body);
  font-size: 14px;
  color: var(--c-text2);
  line-height: 1.7;
}

.day-raw {
  background: var(--c-bg);
  padding: 14px;
  border-radius: var(--radius-sm);
  font-family: 'DM Sans', monospace;
  font-size: 12px;
  color: var(--c-text2);
  white-space: pre-wrap;
  word-break: break-all;
  overflow-x: auto;
}

/* ═══ 预算详情 ═══ */
.budget-card {
  background: var(--c-surface);
  border-radius: var(--radius);
  padding: 28px;
  border: 1px solid var(--c-border);
}

.budget-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
  gap: 16px;
}

.budget-item {
  padding: 16px;
  background: var(--c-bg);
  border-radius: var(--radius-sm);
}

.budget-key {
  display: block;
  font-family: var(--font-body);
  font-size: 12px;
  font-weight: 600;
  color: var(--c-text3);
  text-transform: uppercase;
  letter-spacing: 0.06em;
  margin-bottom: 6px;
}

.budget-val {
  font-family: var(--font-display);
  font-size: 20px;
  font-weight: 500;
  color: var(--c-accent);
  display: block;
}

.budget-percent {
  font-family: var(--font-body);
  font-size: 12px;
  font-weight: 600;
  color: var(--c-text3);
  margin-top: 2px;
}

.budget-tip {
  font-family: var(--font-body);
  font-size: 12px;
  font-style: italic;
  color: var(--c-text2);
  margin-top: 4px;
  padding-top: 6px;
  border-top: 1px solid var(--c-border);
}

.budget-raw {
  background: var(--c-bg);
  padding: 14px;
  border-radius: var(--radius-sm);
  font-family: 'DM Sans', monospace;
  font-size: 12px;
  color: var(--c-text2);
  white-space: pre-wrap;
  word-break: break-all;
}

.budget-text {
  font-family: var(--font-body);
  font-size: 14px;
  color: var(--c-text2);
  line-height: 1.7;
  padding: 14px;
  background: var(--c-bg);
  border-radius: var(--radius-sm);
}

/* ═══ AI 调整面板 ═══ */
.adjust-overlay {
  position: fixed;
  inset: 0;
  background: rgba(13, 11, 9, 0.5);
  z-index: 2000;
  display: flex;
  justify-content: flex-end;
}

.adjust-panel {
  width: 460px;
  max-width: 100vw;
  height: 100vh;
  background: #fff;
  display: flex;
  flex-direction: column;
  box-shadow: -8px 0 40px rgba(13, 11, 9, 0.2);
}

/* 面板头部 */
.panel-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 24px 24px 20px;
  border-bottom: 1.5px solid rgba(13, 11, 9, 0.08);
  flex-shrink: 0;
}

.panel-title {
  display: flex;
  align-items: center;
  gap: 12px;
}

.panel-icon {
  width: 40px;
  height: 40px;
  border-radius: 12px;
  background: rgba(212, 133, 106, 0.1);
  color: var(--c-accent);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.panel-header h3 {
  font-family: var(--font-display);
  font-size: 18px;
  font-weight: 600;
  color: var(--c-text);
}

.panel-header p {
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--c-text2);
  margin-top: 2px;
}

.panel-close {
  background: none;
  border: none;
  color: var(--c-text3);
  cursor: pointer;
  padding: 6px;
  border-radius: 8px;
  transition: all 0.2s;
}

.panel-close:hover {
  color: var(--c-text);
  background: var(--c-bg);
}

/* 快捷操作 */
.quick-actions {
  padding: 20px 24px 0;
  flex-shrink: 0;
}

.qa-label {
  display: block;
  font-family: var(--font-body);
  font-size: 11px;
  font-weight: 600;
  color: var(--c-text3);
  text-transform: uppercase;
  letter-spacing: 0.1em;
  margin-bottom: 10px;
}

.qa-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.qa-chip {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-family: var(--font-body);
  font-size: 13px;
  font-weight: 500;
  color: var(--c-text);
  background: var(--c-bg);
  border: 1.5px solid rgba(13, 11, 9, 0.12);
  padding: 7px 14px;
  border-radius: var(--radius-pill);
  cursor: pointer;
  transition: all 0.25s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.qa-chip:hover {
  border-color: rgba(212, 133, 106, 0.3);
  color: var(--c-accent);
  transform: translateY(-1px);
  box-shadow: 0 3px 10px rgba(0, 0, 0, 0.04);
}

.qa-emoji {
  font-size: 14px;
}

/* 输入区 */
.panel-input {
  padding: 20px 24px;
  flex: 1;
  display: flex;
  flex-direction: column;
}

.input-box {
  position: relative;
  flex: 1;
}

.input-box textarea {
  width: 100%;
  height: 100%;
  border: 1.5px solid rgba(13, 11, 9, 0.15);
  border-radius: var(--radius-sm);
  padding: 14px 50px 14px 16px;
  font-family: var(--font-body);
  font-size: 14px;
  color: var(--c-text);
  background: #fff;
  resize: none;
  transition: border-color 0.2s;
  box-sizing: border-box;
  min-height: 120px;
}

.input-box textarea:focus {
  outline: none;
  border-color: var(--c-accent);
}

.input-box textarea::placeholder {
  color: var(--c-text3);
}

.send-btn {
  position: absolute;
  bottom: 12px;
  right: 12px;
  width: 36px;
  height: 36px;
  border-radius: 10px;
  border: none;
  background: var(--c-text);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.25s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.send-btn:hover:not(:disabled) {
  background: #2a2520;
  transform: scale(1.08);
}

.send-btn:active:not(:disabled) {
  transform: scale(0.95);
}

.send-btn:disabled {
  opacity: 0.3;
  cursor: not-allowed;
}

.input-hint {
  display: block;
  text-align: right;
  font-family: var(--font-body);
  font-size: 12px;
  color: var(--c-text2);
  margin-top: 8px;
}

/* 取消按钮 */
.cancel-btn {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-family: var(--font-body);
  font-size: 12px;
  font-weight: 600;
  color: var(--c-text3);
  background: none;
  border: 1px solid var(--c-border);
  padding: 4px 12px;
  border-radius: var(--radius-pill);
  cursor: pointer;
  transition: all 0.2s;
}

.cancel-btn:hover {
  color: var(--c-red, #C8553D);
  border-color: rgba(200, 85, 61, 0.3);
  background: rgba(200, 85, 61, 0.06);
}

/* 进度区底部 */
.progress-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

/* 流式响应区 */
.panel-response {
  flex: 1;
  padding: 24px;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.msg {
  display: flex;
  gap: 10px;
  animation: msgIn 0.4s cubic-bezier(0.16, 1, 0.3, 1) both;
}

@keyframes msgIn {
  from {
    opacity: 0;
    transform: translateY(12px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.msg-avatar {
  width: 32px;
  height: 32px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  font-family: var(--font-body);
  font-size: 12px;
  font-weight: 600;
}

.msg-avatar-user {
  background: #f0ece8;
  color: var(--c-text);
  border: 1px solid rgba(13, 11, 9, 0.1);
}

.msg-avatar-ai {
  background: rgba(212, 133, 106, 0.15);
  color: var(--c-accent);
}

.msg-bubble {
  padding: 12px 16px;
  border-radius: 14px;
  font-family: var(--font-body);
  font-size: 14px;
  line-height: 1.6;
  max-width: 85%;
}

.msg-bubble-user {
  background: #f5f3f0;
  color: var(--c-text);
  border: 1px solid rgba(13, 11, 9, 0.1);
  border-radius: 14px 14px 4px 14px;
}

.msg-bubble-ai {
  background: rgba(212, 133, 106, 0.1);
  color: var(--c-text);
  border: 1px solid rgba(212, 133, 106, 0.2);
  border-radius: 14px 14px 14px 4px;
}

/* 思考动画 */
.ai-thinking {
  display: flex;
  gap: 6px;
  padding: 4px 0;
}

.thinking-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--c-accent);
  opacity: 0.6;
  animation: thinkBounce 1.2s ease-in-out infinite;
}

.thinking-dot:nth-child(2) { animation-delay: 0.15s; }
.thinking-dot:nth-child(3) { animation-delay: 0.3s; }

@keyframes thinkBounce {
  0%, 60%, 100% { transform: translateY(0); opacity: 0.4; }
  30% { transform: translateY(-6px); opacity: 1; }
}

/* 完成状态 */
.ai-done {
  display: flex;
  align-items: center;
  gap: 8px;
  color: var(--c-green);
}

.ai-done svg {
  flex-shrink: 0;
}

/* 流式内容显示 */
.ai-streaming-content {
  font-size: 13px;
  line-height: 1.7;
  color: var(--c-text2);
  white-space: pre-wrap;
  word-break: break-word;
}

.cursor-blink {
  display: inline;
  font-weight: 700;
  color: var(--c-accent);
  animation: cursorBlink 0.8s step-end infinite;
}

@keyframes cursorBlink {
  0%, 100% { opacity: 1; }
  50% { opacity: 0; }
}

/* 进度条 */
.stream-progress {
  padding: 0 42px;
}

.progress-bar {
  height: 4px;
  background: rgba(13, 11, 9, 0.08);
  border-radius: 2px;
  overflow: hidden;
  margin-bottom: 8px;
}

.progress-fill {
  height: 100%;
  background: linear-gradient(90deg, var(--c-accent), var(--c-accent2));
  border-radius: 2px;
  animation: progressFlow 2s ease-in-out infinite;
}

@keyframes progressFlow {
  0% { width: 0%; }
  50% { width: 70%; }
  100% { width: 100%; }
}

.progress-text {
  font-family: var(--font-body);
  font-size: 13px;
  font-weight: 500;
  color: var(--c-text2);
}

/* 底部操作 */
.panel-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding: 16px 24px;
  border-top: 1.5px solid rgba(13, 11, 9, 0.08);
  flex-shrink: 0;
}

.btn-cancel {
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 500;
  padding: 10px 22px;
  border-radius: var(--radius-pill);
  border: 1.5px solid var(--c-border);
  background: var(--c-surface);
  color: var(--c-text2);
  cursor: pointer;
  transition: all 0.2s;
}

.btn-cancel:hover {
  background: var(--c-bg);
}

.btn-submit {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 600;
  padding: 10px 24px;
  border-radius: var(--radius-pill);
  border: none;
  background: var(--c-text);
  color: #fff;
  cursor: pointer;
  transition: all 0.3s cubic-bezier(0.34, 1.56, 0.64, 1);
}

.btn-submit:hover:not(:disabled) {
  background: #2a2520;
  transform: translateY(-1px);
}

.btn-submit:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

.btn-loading {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.spinner {
  width: 15px;
  height: 15px;
  border: 2px solid rgba(255, 255, 255, 0.25);
  border-top-color: #fff;
  border-radius: 50%;
  animation: spin 0.6s linear infinite;
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

/* 面板动效 */
.panel-enter-active {
  transition: opacity 0.3s ease;
}
.panel-enter-active .adjust-panel {
  transition: transform 0.4s cubic-bezier(0.16, 1, 0.3, 1);
}
.panel-leave-active {
  transition: opacity 0.25s ease;
}
.panel-leave-active .adjust-panel {
  transition: transform 0.25s ease;
}
.panel-enter-from {
  opacity: 0;
}
.panel-enter-from .adjust-panel {
  transform: translateX(100%);
}
.panel-leave-to {
  opacity: 0;
}
.panel-leave-to .adjust-panel {
  transform: translateX(100%);
}

/* ═══ 实际开销 ═══ */
.expense-overview {
  display: flex;
  align-items: center;
  gap: 28px;
  flex-wrap: wrap;
  background: var(--c-surface);
  border-radius: var(--radius);
  padding: 24px 28px;
  border: 1px solid var(--c-border);
  margin-bottom: 24px;
}

.expense-stat {
  text-align: center;
}

.expense-stat-label {
  display: block;
  font-family: var(--font-body);
  font-size: 11px;
  font-weight: 600;
  color: var(--c-text3);
  text-transform: uppercase;
  letter-spacing: 0.08em;
  margin-bottom: 4px;
}

.expense-stat-val {
  font-family: var(--font-display);
  font-size: 22px;
  font-weight: 500;
  color: var(--c-text);
}

.expense-stat-val.spent { color: var(--c-accent); }
.expense-stat-val.ok { color: var(--c-green); }
.expense-stat-val.over { color: var(--c-red); }

.budget-bar {
  flex: 1;
  min-width: 120px;
  height: 8px;
  background: rgba(13, 11, 9, 0.06);
  border-radius: 4px;
  overflow: hidden;
}

.budget-bar-fill {
  height: 100%;
  background: linear-gradient(90deg, var(--c-green), #7BC88F);
  border-radius: 4px;
  transition: width 0.5s ease;
}

.budget-bar-fill.over {
  background: linear-gradient(90deg, var(--c-accent), var(--c-red));
}

.expense-days {
  display: flex;
  flex-direction: column;
  gap: 16px;
  margin-bottom: 24px;
}

.expense-day {
  background: var(--c-surface);
  border-radius: var(--radius-sm);
  border: 1px solid var(--c-border);
  overflow: hidden;
}

.expense-day-head {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 16px;
  background: rgba(13, 11, 9, 0.02);
  border-bottom: 1px solid var(--c-border);
}

.expense-day-label {
  font-family: var(--font-body);
  font-size: 13px;
  font-weight: 600;
  color: var(--c-text);
}

.expense-day-total {
  font-family: var(--font-display);
  font-size: 15px;
  font-weight: 500;
  color: var(--c-accent);
  margin-right: auto;
}

.expense-add-btn {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-family: var(--font-body);
  font-size: 12px;
  font-weight: 600;
  color: var(--c-accent);
  background: none;
  border: 1px solid rgba(212, 133, 106, 0.25);
  padding: 4px 12px;
  border-radius: var(--radius-pill);
  cursor: pointer;
  transition: all 0.2s;
}

.expense-add-btn:hover {
  background: rgba(212, 133, 106, 0.08);
  border-color: var(--c-accent);
}

.expense-items {
  padding: 4px 0;
}

.expense-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 16px;
  border-bottom: 1px solid var(--c-border);
}

.expense-item:last-child { border-bottom: none; }

.exp-icon { font-size: 16px; flex-shrink: 0; }

.exp-desc {
  flex: 1;
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--c-text2);
}

.exp-amount {
  font-family: var(--font-display);
  font-size: 14px;
  font-weight: 500;
  color: var(--c-text);
}

.exp-delete {
  background: none;
  border: none;
  color: var(--c-text3);
  cursor: pointer;
  padding: 4px;
  border-radius: 6px;
  opacity: 0;
  transition: all 0.2s;
}

.expense-item:hover .exp-delete { opacity: 1; }
.exp-delete:hover { color: var(--c-red); background: rgba(200, 85, 61, 0.08); }

.expense-summary {
  background: var(--c-surface);
  border-radius: var(--radius-sm);
  padding: 18px 20px;
  border: 1px solid var(--c-border);
}

.summary-title {
  display: block;
  font-family: var(--font-body);
  font-size: 12px;
  font-weight: 600;
  color: var(--c-text3);
  text-transform: uppercase;
  letter-spacing: 0.08em;
  margin-bottom: 14px;
}

.summary-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.summary-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 14px;
  background: var(--c-bg);
  border-radius: var(--radius-sm);
}

.summary-icon { font-size: 16px; }

.summary-label {
  font-family: var(--font-body);
  font-size: 13px;
  color: var(--c-text2);
}

.summary-val {
  font-family: var(--font-display);
  font-size: 14px;
  font-weight: 600;
  color: var(--c-accent);
}

/* 记账弹窗 */
.expense-modal {
  background: #fff;
  border-radius: var(--radius);
  width: 420px;
  max-width: 92vw;
  box-shadow: 0 24px 80px rgba(13, 11, 9, 0.2);
  overflow: hidden;
}

.expense-modal .modal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 24px 28px;
  border-bottom: 1px solid var(--c-border);
}

.expense-modal .modal-header h3 {
  font-family: var(--font-display);
  font-size: 20px;
  font-weight: 500;
  color: var(--c-text);
}

.expense-modal .modal-close {
  background: none;
  border: none;
  color: var(--c-text3);
  cursor: pointer;
  padding: 4px;
  transition: color 0.2s;
}

.expense-modal .modal-close:hover { color: var(--c-text); }

.expense-modal-body { padding: 24px 28px; }

.exp-form-group {
  margin-bottom: 18px;
}

.exp-form-group:last-child { margin-bottom: 0; }

.exp-form-group label {
  display: block;
  font-family: var(--font-body);
  font-size: 12px;
  font-weight: 600;
  color: var(--c-text2);
  text-transform: uppercase;
  letter-spacing: 0.08em;
  margin-bottom: 10px;
}

.exp-cat-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
}

.exp-cat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  padding: 12px 8px;
  border: 1.5px solid rgba(13, 11, 9, 0.12);
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.2s;
}

.exp-cat-item:hover {
  border-color: rgba(212, 133, 106, 0.3);
}

.exp-cat-item.active {
  border-color: var(--c-accent);
  background: rgba(212, 133, 106, 0.06);
}

.exp-cat-icon { font-size: 20px; }

.exp-cat-label {
  font-family: var(--font-body);
  font-size: 12px;
  font-weight: 500;
  color: var(--c-text);
}

.exp-input {
  width: 100%;
  border: 1.5px solid rgba(13, 11, 9, 0.15);
  border-radius: 12px;
  padding: 12px 16px;
  font-family: var(--font-body);
  font-size: 14px;
  color: var(--c-text);
  background: #fff;
  transition: border-color 0.2s;
  box-sizing: border-box;
}

.exp-input:focus {
  outline: none;
  border-color: var(--c-accent);
}

.exp-input::placeholder { color: var(--c-text3); }

.expense-modal .modal-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
  padding: 0 28px 24px;
}

/* ═══ 拖拽手柄 ═══ */
.drag-handle {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 20px;
  flex-shrink: 0;
  cursor: grab;
  color: var(--c-text3);
  opacity: 0.4;
  transition: opacity 0.2s;
}

.spot-row:hover .drag-handle {
  opacity: 0.8;
}

.drag-handle:active {
  cursor: grabbing;
}

.spot-row.dragging {
  opacity: 0.4;
}

.spot-row.drag-over {
  border-top: 2px solid var(--c-accent);
}

/* ═══ 景点操作按钮 ═══ */
.spot-actions {
  display: flex;
  flex-direction: column;
  gap: 4px;
  flex-shrink: 0;
  opacity: 0;
  transition: opacity 0.2s;
}

.spot-row:hover .spot-actions {
  opacity: 1;
}

.spot-action-btn {
  width: 28px;
  height: 28px;
  border-radius: 8px;
  border: 1px solid var(--c-border);
  background: var(--c-surface);
  color: var(--c-text3);
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.2s;
}

.spot-action-btn:hover {
  border-color: rgba(212, 133, 106, 0.3);
  color: var(--c-accent);
  background: rgba(212, 133, 106, 0.05);
}

.spot-action-btn.danger:hover {
  border-color: rgba(200, 85, 61, 0.3);
  color: var(--c-red);
  background: rgba(200, 85, 61, 0.05);
}

/* ═══ 冲突警告 ═══ */
.conflict-warn {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  padding: 10px 14px;
  margin-bottom: 14px;
  background: rgba(242, 143, 59, 0.08);
  border: 1px solid rgba(242, 143, 59, 0.2);
  border-radius: var(--radius-sm);
  font-family: var(--font-body);
  font-size: 13px;
  color: #B8860B;
  line-height: 1.5;
}

.conflict-warn svg {
  flex-shrink: 0;
  margin-top: 1px;
  color: #D4856A;
}

/* ═══ 景点替换弹窗 ═══ */
.replace-modal {
  background: #fff;
  border-radius: var(--radius);
  width: 520px;
  max-width: 92vw;
  max-height: 70vh;
  display: flex;
  flex-direction: column;
  box-shadow: 0 24px 80px rgba(13, 11, 9, 0.2);
  overflow: hidden;
}

.replace-modal .modal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 24px 28px;
  border-bottom: 1px solid var(--c-border);
}

.replace-modal .modal-header h3 {
  font-family: var(--font-display);
  font-size: 20px;
  font-weight: 500;
  color: var(--c-text);
}

.replace-modal .modal-close {
  background: none;
  border: none;
  color: var(--c-text3);
  cursor: pointer;
  padding: 4px;
  transition: color 0.2s;
}

.replace-modal .modal-close:hover {
  color: var(--c-text);
}

.replace-body {
  flex: 1;
  overflow-y: auto;
  padding: 20px 28px;
}

.replace-search {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 16px;
  border: 1.5px solid rgba(13, 11, 9, 0.15);
  border-radius: var(--radius-sm);
  margin-bottom: 16px;
  transition: border-color 0.2s;
}

.replace-search:focus-within {
  border-color: var(--c-accent);
}

.replace-search svg {
  flex-shrink: 0;
  color: var(--c-text3);
}

.replace-search input {
  flex: 1;
  border: none;
  outline: none;
  background: none;
  font-family: var(--font-body);
  font-size: 14px;
  color: var(--c-text);
}

.replace-search input::placeholder {
  color: var(--c-text3);
}

.replace-results {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.replace-item {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 12px 14px;
  border-radius: var(--radius-sm);
  border: 1px solid var(--c-border);
  cursor: pointer;
  transition: all 0.2s;
}

.replace-item:hover {
  border-color: rgba(212, 133, 106, 0.3);
  background: rgba(212, 133, 106, 0.03);
}

.replace-item-img {
  width: 48px;
  height: 48px;
  border-radius: 10px;
  background-color: #2a2520;
  background-size: cover;
  background-position: center;
  flex-shrink: 0;
}

.replace-item-info {
  flex: 1;
  min-width: 0;
}

.replace-item-name {
  display: block;
  font-family: var(--font-body);
  font-size: 14px;
  font-weight: 600;
  color: var(--c-text);
  margin-bottom: 2px;
}

.replace-item-meta {
  font-family: var(--font-body);
  font-size: 12px;
  color: var(--c-text3);
}

.replace-item-rating {
  font-family: var(--font-display);
  font-size: 14px;
  font-weight: 600;
  color: var(--c-accent);
  flex-shrink: 0;
}

.replace-empty {
  text-align: center;
  padding: 40px 0;
  color: var(--c-text3);
  font-family: var(--font-body);
  font-size: 14px;
}

/* 弹窗动效 */
.modal-enter-active {
  transition: opacity 0.3s ease;
}
.modal-enter-active .replace-modal {
  transition: transform 0.35s cubic-bezier(0.16, 1, 0.3, 1), opacity 0.3s;
}
.modal-leave-active {
  transition: opacity 0.2s ease;
}
.modal-leave-active .replace-modal {
  transition: transform 0.2s ease, opacity 0.2s;
}
.modal-enter-from {
  opacity: 0;
}
.modal-enter-from .replace-modal {
  transform: translateY(24px) scale(0.96);
  opacity: 0;
}
.modal-leave-to {
  opacity: 0;
}
.modal-leave-to .replace-modal {
  transform: translateY(12px) scale(0.98);
  opacity: 0;
}

/* ═══ 版本历史 ═══ */
.version-timeline {
  position: relative;
  padding: 8px 0 8px 32px;
  min-height: 60px;
}

.version-line {
  position: absolute;
  left: 15px;
  top: 0;
  bottom: 0;
  width: 2px;
  background: linear-gradient(180deg, var(--accent, #4f6ef7) 0%, var(--border, #e2e8f0) 60%);
  border-radius: 1px;
}

.version-item {
  position: relative;
  margin-bottom: 20px;
}

.version-item:last-child {
  margin-bottom: 0;
}

.version-dot {
  position: absolute;
  left: -23px;
  top: 18px;
  width: 12px;
  height: 12px;
  border-radius: 50%;
  border: 2.5px solid var(--border, #e2e8f0);
  background: var(--bg-card, #fff);
  z-index: 1;
  transition: all 0.25s ease;
}

.version-dot.current {
  border-color: var(--accent, #4f6ef7);
  background: var(--accent, #4f6ef7);
  box-shadow: 0 0 0 4px rgba(79, 110, 247, 0.15);
}

.version-dot.parent {
  border-color: var(--text-muted, #94a3b8);
  background: var(--text-muted, #94a3b8);
}

.version-dot.child {
  border-color: var(--success, #22c55e);
  background: var(--success, #22c55e);
}

.version-card {
  background: var(--bg-card, #fff);
  border: 1px solid var(--border, #e2e8f0);
  border-radius: 12px;
  padding: 14px 16px;
  cursor: default;
  transition: all 0.2s ease;
}

.version-card:not(.current) {
  cursor: pointer;
}

.version-card:not(.current):hover {
  border-color: var(--accent, #4f6ef7);
  box-shadow: 0 2px 12px rgba(79, 110, 247, 0.08);
  transform: translateX(4px);
}

.version-card.current {
  border-color: var(--accent, #4f6ef7);
  background: linear-gradient(135deg, rgba(79, 110, 247, 0.03) 0%, rgba(79, 110, 247, 0.01) 100%);
}

.version-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6px;
}

.version-badge {
  font-size: 12px;
  font-weight: 600;
  padding: 2px 10px;
  border-radius: 20px;
  letter-spacing: 0.3px;
}

.version-badge.current {
  background: var(--accent, #4f6ef7);
  color: #fff;
}

.version-badge.parent {
  background: var(--bg-muted, #f1f5f9);
  color: var(--text-muted, #64748b);
}

.version-badge.child {
  background: rgba(34, 197, 94, 0.12);
  color: var(--success, #16a34a);
}

.version-time {
  font-size: 12px;
  color: var(--text-muted, #94a3b8);
}

.version-title {
  font-size: 14px;
  font-weight: 500;
  color: var(--text-primary, #1e293b);
  margin: 0 0 4px;
  line-height: 1.4;
}

.version-card:not(.current):hover .version-title {
  color: var(--accent, #4f6ef7);
}

.version-desc {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  font-size: 13px;
  color: var(--text-secondary, #64748b);
  margin: 0;
  line-height: 1.5;
}

.version-desc svg {
  flex-shrink: 0;
  margin-top: 3px;
  color: var(--text-muted, #94a3b8);
}

/* ═══ 响应式 ═══ */
@media (max-width: 768px) {
  .overview-card {
    padding: 24px;
  }

  .overview-stats {
    flex-wrap: wrap;
    gap: 16px;
  }

  .stat-divider {
    display: none;
  }

  .stat-item {
    flex: 1;
    min-width: 80px;
  }

  .day-timeline {
    padding-left: 40px;
  }

  .day-node {
    left: -36px;
    width: 24px;
    height: 24px;
  }

  .day-num {
    font-size: 10px;
  }

  .day-line {
    left: 14px;
  }

  .day-card {
    padding: 18px 20px;
  }

  .spot-row {
    gap: 12px;
  }

  .spot-actions {
    opacity: 1;
  }

  .drag-handle {
    opacity: 0.6;
  }

  .spot-timeline {
    width: 44px;
  }

  .spot-arrival {
    font-size: 12px;
  }

  .spot-departure {
    font-size: 11px;
  }

  .spot-thumb {
    width: 52px;
    height: 52px;
    border-radius: 10px;
  }

  .budget-grid {
    grid-template-columns: 1fr 1fr;
  }

  .expense-overview {
    gap: 16px;
    padding: 18px 20px;
  }

  .expense-stat-val {
    font-size: 18px;
  }

  .exp-cat-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 480px) {
  .detail-head {
    flex-direction: column;
    align-items: flex-start;
    gap: 16px;
  }

  .budget-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 520px) {
  .adjust-panel {
    width: 100vw;
  }

  .qa-chips {
    gap: 6px;
  }

  .qa-chip {
    font-size: 12px;
    padding: 6px 12px;
  }

  .panel-header {
    padding: 18px 18px 16px;
  }

  .quick-actions {
    padding: 16px 18px 0;
  }

  .panel-input {
    padding: 16px 18px;
  }

  .panel-response {
    padding: 18px;
  }

  .panel-footer {
    padding: 14px 18px;
  }
}

.detail-empty {
  min-height: 50vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  text-align: center;
  color: var(--c-text, #0D0B09);
}
.detail-empty h2 { margin: 0; font-size: 22px; }
.detail-empty p { margin: 0; color: var(--c-text-sub, #8A817B); font-size: 14px; }
.empty-back-btn {
  margin-top: 10px; padding: 10px 22px; border-radius: 100px; border: 1px solid var(--c-accent, #C8553D);
  background: transparent; color: var(--c-accent, #C8553D); cursor: pointer; font-size: 14px;
}
.empty-back-btn:hover { background: var(--c-accent, #C8553D); color: #fff; }

/* ═══ 地图 ═══ */
.map-day-filter { display: flex; flex-wrap: wrap; align-items: center; gap: 8px; margin-bottom: 12px; }
.map-day-chip {
  padding: 6px 14px; border-radius: 100px; border: 1px solid var(--c-border, #e8e6e1);
  background: var(--c-surface, #fff); color: var(--c-text2, #5A5550);
  font-size: 13px; cursor: pointer; transition: all .2s;
}
.map-day-chip:hover { border-color: var(--c-accent, #D4856A); }
.map-day-chip.active { background: var(--c-accent, #D4856A); border-color: var(--c-accent, #D4856A); color: #fff; }
.map-hint { margin-left: auto; font-size: 12px; color: var(--c-text3, #9A9590); }
.spot-row.map-active {
  outline: 2px solid var(--c-accent, #D4856A);
  outline-offset: 2px;
  background: rgba(212, 133, 106, .06);
}
</style>
