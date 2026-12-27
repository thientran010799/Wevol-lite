<template>
  <div v-if="trip">

    <!-- Back -->
    <button
      class="inline-flex items-center gap-1 text-sm mb-6 hover:opacity-70 transition"
      style="color: var(--color-text-muted)"
      @click="handleBack"
    >
      ← Back to Trips
    </button>

    <!-- Header card -->
    <div
      class="rounded-2xl px-8 py-6 mb-6"
      :style="isEditing
        ? 'background: var(--color-surface); border: 2px dashed var(--color-primary)'
        : 'background: var(--color-sidebar)'"
    >

      <!-- View mode -->
      <template v-if="!isEditing">
        <div class="flex items-start justify-between">
          <div>
            <h1 class="text-xl font-bold mb-1" style="color: var(--color-text)">{{ trip.name }}</h1>
            <p class="text-sm" style="color: var(--color-sidebar-text)">{{ trip.dates }}</p>
          </div>
          <div class="flex items-center gap-3">
            <span class="text-xs px-3 py-1 rounded-full capitalize font-medium"
                  :style="statusBadgeStyle[trip.status]">
              {{ trip.status }}
            </span>
            <button
              class="px-4 py-1.5 rounded-lg text-sm font-medium transition"
              style="background: var(--color-bg); border: 1px solid var(--color-border); color: var(--color-text-muted)"
              @click="startEdit"
            >
              Edit
            </button>
          </div>
        </div>
        <div class="flex gap-6 mt-5">
          <div>
            <p class="text-xs" style="color: var(--color-sidebar-text)">Budget</p>
            <p class="text-sm font-semibold mt-0.5" style="color: var(--color-primary)">{{ trip.budget || '—' }}</p>
          </div>
          <div>
            <p class="text-xs" style="color: var(--color-sidebar-text)">Duration</p>
            <p class="text-sm font-semibold mt-0.5" style="color: var(--color-text)">{{ trip.duration || '—' }}</p>
          </div>
        </div>
        <p v-if="trip.notes" class="mt-4 text-sm leading-relaxed" style="color: var(--color-sidebar-text)">
          {{ trip.notes }}
        </p>
      </template>

      <!-- Edit mode -->
      <template v-else>
        <div class="flex items-center justify-between mb-6">
          <p class="text-sm font-semibold" style="color: var(--color-text-muted)">Editing trip</p>
          <div class="flex gap-2">
            <button
              class="px-4 py-1.5 rounded-lg text-sm font-medium transition"
              style="background: var(--color-bg); border: 1px solid var(--color-border); color: var(--color-text-muted)"
              @click="cancelEdit"
            >
              Cancel
            </button>
            <button
              class="px-4 py-1.5 rounded-lg text-sm font-medium text-white transition"
              :style="saving ? 'background: var(--color-primary-dark); opacity:0.7' : 'background: var(--color-primary)'"
              :disabled="saving"
              @click="saveEdit"
            >
              {{ saving ? 'Saving…' : 'Save' }}
            </button>
          </div>
        </div>

        <!-- Name -->
        <div class="mb-4">
          <label class="block text-xs font-medium mb-1.5" style="color: var(--color-text-muted)">Trip name *</label>
          <input
            v-model="form.name"
            type="text"
            placeholder="Where are you going?"
            class="w-full rounded-lg px-3 py-2 text-sm outline-none"
            :style="fieldStyle(focusedField === 'name')"
            @focus="focusedField = 'name'"
            @blur="focusedField = null"
          />
        </div>

        <!-- Dates -->
        <div class="grid grid-cols-2 gap-4 mb-4">
          <div>
            <label class="block text-xs font-medium mb-1.5" style="color: var(--color-text-muted)">Start date</label>
            <input
              v-model="form.start_date"
              type="date"
              class="w-full rounded-xl px-4 py-2 text-sm outline-none"
              :style="fieldStyle(focusedField === 'start_date')"
              @focus="focusedField = 'start_date'"
              @blur="focusedField = null"
            />
          </div>
          <div>
            <label class="block text-xs font-medium mb-1.5" style="color: var(--color-text-muted)">End date</label>
            <input
              v-model="form.end_date"
              type="date"
              class="w-full rounded-xl px-4 py-2 text-sm outline-none"
              :style="fieldStyle(focusedField === 'end_date')"
              @focus="focusedField = 'end_date'"
              @blur="focusedField = null"
            />
          </div>
        </div>

        <!-- Status -->
        <div class="mb-4">
          <label class="block text-xs font-medium mb-2" style="color: var(--color-text-muted)">Status</label>
          <div class="grid grid-cols-4 gap-2">
            <button
              v-for="(emoji, status) in statusEmoji"
              :key="status"
              class="flex flex-col items-center gap-1 py-2.5 rounded-xl text-xs font-medium transition cursor-pointer"
              :style="form.status === status ? statusActiveStyle : statusDefaultStyle"
              @click="form.status = status"
            >
              <span class="text-xl">{{ emoji }}</span>
              <span class="capitalize">{{ status }}</span>
            </button>
          </div>
        </div>

        <!-- Budget + Currency -->
        <div class="grid grid-cols-2 gap-4 mb-4">
          <div>
            <label class="block text-xs font-medium mb-1.5" style="color: var(--color-text-muted)">Budget</label>
            <div class="relative">
              <input
                type="text"
                inputmode="numeric"
                :value="budgetDisplay"
                placeholder="0"
                class="w-full rounded-xl px-4 py-2 text-sm outline-none"
                style="padding-right: 3.2rem"
                :style="fieldStyle(focusedField === 'raw_budget')"
                @focus="onBudgetFocus"
                @input="onBudgetInput"
                @blur="onBudgetBlur"
              />
              <span class="absolute right-3 top-1/2 -translate-y-1/2 text-xs font-medium pointer-events-none"
                    style="color: var(--color-text-muted)">
                {{ form.currency }}
              </span>
            </div>
          </div>
          <div>
            <label class="block text-xs font-medium mb-1.5" style="color: var(--color-text-muted)">Currency</label>
            <select
              v-model="form.currency"
              class="w-full rounded-xl px-4 py-2 text-sm outline-none"
              :style="fieldStyle(focusedField === 'currency')"
              @focus="focusedField = 'currency'"
              @blur="focusedField = null"
              @change="reformatBudget"
            >
              <option value="VND">VND — Vietnamese Dong</option>
              <option value="USD">USD — US Dollar</option>
              <option value="EUR">EUR — Euro</option>
              <option value="THB">THB — Thai Baht</option>
            </select>
          </div>
        </div>

        <!-- Notes -->
        <div>
          <label class="block text-xs font-medium mb-1.5" style="color: var(--color-text-muted)">Notes</label>
          <textarea
            v-model="form.notes"
            rows="3"
            placeholder="Any plans or ideas for this trip…"
            class="w-full rounded-lg px-3 py-2 text-sm outline-none resize-none"
            :style="fieldStyle(focusedField === 'notes')"
            @focus="focusedField = 'notes'"
            @blur="focusedField = null"
          />
        </div>
      </template>
    </div>

    <!-- Budget tracker -->
    <div
      v-if="trip.raw_budget || totalSpent > 0"
      class="rounded-xl px-6 py-5 mb-6"
      style="background: var(--color-surface); border: 1px solid var(--color-border)"
    >
      <div class="flex items-center justify-between" :class="{ 'mb-3': !budgetCollapsed }">
        <div class="flex items-center">
          <CollapseToggle :expanded="!budgetCollapsed" controls="trip-budget-body" label="budget" @click="toggleBudget" />
          <p class="text-xs font-semibold uppercase tracking-wider" style="color: var(--color-text-muted)">Budget</p>
        </div>
        <p v-if="trip.raw_budget" class="text-xs font-medium" :style="overBudget ? 'color: #e05050' : 'color: var(--color-text-muted)'">
          {{ overBudget ? 'Over budget' : budgetPct + '% used' }}
        </p>
        <p v-else-if="budgetCollapsed" class="text-xs font-medium" style="color: var(--color-text-muted)">
          {{ formatCost(totalSpent) }} spent
        </p>
      </div>

      <div v-show="!budgetCollapsed" id="trip-budget-body">
        <!-- Amounts row -->
        <div class="flex items-end justify-between mb-3">
          <div>
            <p class="text-xs mb-0.5" style="color: var(--color-text-muted)">Spent so far</p>
            <p class="text-base font-bold" style="color: var(--color-text)">
              {{ totalSpent > 0 ? formatCost(totalSpent) : '—' }}
            </p>
          </div>
          <div v-if="trip.raw_budget" class="text-right">
            <p class="text-xs mb-0.5" style="color: var(--color-text-muted)">Budget</p>
            <p class="text-base font-bold" style="color: var(--color-text)">{{ trip.budget }}</p>
          </div>
        </div>

        <!-- Progress bar (only when budget is set) -->
        <div v-if="trip.raw_budget" class="rounded-full overflow-hidden" style="height: 6px; background: var(--color-border)">
          <div
            class="h-full rounded-full transition-all"
            :style="{
              width: Math.min(budgetPct, 100) + '%',
              background: overBudget ? '#e05050' : budgetPct >= 80 ? '#d97706' : 'var(--color-primary)',
            }"
          />
        </div>

        <!-- Remaining -->
        <p v-if="trip.raw_budget && !overBudget" class="text-xs mt-2" style="color: var(--color-text-muted)">
          {{ (trip.raw_budget - totalSpent).toLocaleString() }} {{ trip.currency || 'VND' }} remaining
        </p>
        <p v-else-if="trip.raw_budget && overBudget" class="text-xs mt-2" style="color: #e05050">
          {{ (totalSpent - trip.raw_budget).toLocaleString() }} {{ trip.currency || 'VND' }} over budget
        </p>
      </div>
    </div>

    <!-- Preparation checklist -->
    <div
      class="rounded-xl px-6 py-5 mb-6"
      style="background: var(--color-surface); border: 1px solid var(--color-border)"
    >
      <div class="flex items-center justify-between" :class="{ 'mb-3': !checklistCollapsed }">
        <div class="flex items-center">
          <CollapseToggle :expanded="!checklistCollapsed" controls="trip-checklist-body" label="preparation checklist" @click="toggleChecklist" />
          <p class="text-xs font-semibold uppercase tracking-wider" style="color: var(--color-text-muted)">
            Preparation
          </p>
        </div>
        <p v-if="checklist.length" class="text-xs font-medium" style="color: var(--color-text-muted)">
          {{ preparedDone }}/{{ checklist.length }} done
        </p>
      </div>

      <div v-show="!checklistCollapsed" id="trip-checklist-body">
        <!-- Progress bar -->
        <div
          v-if="checklist.length"
          class="rounded-full overflow-hidden mb-4"
          style="height: 6px; background: var(--color-border)"
        >
          <div
            class="h-full rounded-full transition-all"
            :style="{ width: preparedPct + '%', background: 'var(--color-primary)' }"
          />
        </div>

        <!-- Error banner -->
        <p v-if="checklistError" class="text-xs mb-3" style="color: #e05050">{{ checklistError }}</p>

        <!-- Empty state + quick-start templates -->
        <div v-if="!checklist.length" class="py-4 flex flex-col items-center gap-3">
          <p class="text-sm" style="color: var(--color-text-muted)">Nothing to prepare yet</p>
          <div class="flex flex-wrap justify-center gap-2">
            <button
              v-for="cat in categoryList"
              :key="cat.value"
              class="text-xs font-medium px-3 py-1.5 rounded-lg transition disabled:opacity-50"
              style="border: 0.5px dashed var(--color-primary); color: var(--color-primary-dark); background: var(--color-bg)"
              :disabled="seedingCategory !== null"
              @click="seedTemplate(cat.value)"
            >
              {{ cat.emoji }} {{ cat.label }}
            </button>
          </div>
        </div>

        <!-- Items (draggable) -->
        <draggable
          v-else
          :list="checklist"
          item-key="id"
          handle=".prep-drag-handle"
          class="space-y-0.5"
          @start="captureChecklistOrder"
          @end="persistChecklistOrder"
        >
          <template #item="{ element: item }">
            <div class="group flex items-center gap-2 rounded-lg px-2 py-1.5 -mx-2 transition">
              <!-- Drag handle -->
              <div
                class="prep-drag-handle cursor-grab opacity-50 group-hover:opacity-100 group-focus-within:opacity-100 transition-opacity shrink-0 p-1.5 -m-1.5"
                style="color: var(--color-text-muted); touch-action: none"
              >
                <svg xmlns="http://www.w3.org/2000/svg" width="12" height="12" viewBox="0 0 24 24" fill="currentColor">
                  <circle cx="9" cy="6" r="2"/><circle cx="15" cy="6" r="2"/>
                  <circle cx="9" cy="12" r="2"/><circle cx="15" cy="12" r="2"/>
                  <circle cx="9" cy="18" r="2"/><circle cx="15" cy="18" r="2"/>
                </svg>
              </div>

              <!-- Circular checkbox -->
              <button
                class="w-[18px] h-[18px] rounded-full shrink-0 flex items-center justify-center transition"
                :style="item.is_done
                  ? 'background: var(--color-primary); border: 1.5px solid var(--color-primary)'
                  : 'background: transparent; border: 1.5px solid var(--color-border)'"
                :title="item.is_done ? 'Mark as not done' : 'Mark as done'"
                @click="toggleItem(item)"
              >
                <svg
                  v-if="item.is_done"
                  xmlns="http://www.w3.org/2000/svg" width="10" height="10" viewBox="0 0 24 24"
                  fill="none" stroke="white" stroke-width="4" stroke-linecap="round" stroke-linejoin="round"
                >
                  <polyline points="20 6 9 17 4 12"/>
                </svg>
              </button>

              <!-- Title: inline edit -->
              <input
                v-if="editingItemId === item.id"
                :ref="setEditInputEl"
                v-model="editingTitle"
                type="text"
                maxlength="255"
                class="flex-1 min-w-0 text-sm rounded-md px-2 py-0.5 outline-none"
                style="background: var(--color-bg); border: 1px solid var(--color-primary); color: var(--color-text)"
                @keydown.enter.prevent="commitEdit(item)"
                @keydown.esc="cancelItemEdit"
                @blur="commitEdit(item)"
              />
              <button
                v-else
                class="flex-1 min-w-0 text-left text-sm truncate"
                :style="item.is_done
                  ? 'color: var(--color-text-muted); text-decoration: line-through'
                  : 'color: var(--color-text)'"
                title="Click to rename"
                @click="startItemEdit(item)"
              >
                {{ item.title }}
              </button>

              <!-- Category chip / picker -->
              <div class="relative shrink-0">
                <button
                  v-if="item.category"
                  class="text-[11px] px-2 py-0.5 rounded-full font-medium transition"
                  style="background: var(--color-bg); border: 1px solid var(--color-border); color: var(--color-text-muted)"
                  title="Change tag"
                  @click="openCategoryMenu(item.id)"
                >
                  {{ chipFor(item.category).emoji }} {{ chipFor(item.category).label }}
                </button>
                <button
                  v-else
                  class="text-[11px] px-2 py-0.5 rounded-full font-medium transition opacity-0 group-hover:opacity-100"
                  style="border: 1px dashed var(--color-border); color: var(--color-text-muted); background: transparent"
                  title="Add tag"
                  @click="openCategoryMenu(item.id)"
                >
                  + Tag
                </button>

                <div
                  v-if="categoryMenuFor === item.id"
                  class="absolute right-0 top-full mt-1 z-20 rounded-lg py-1 min-w-[140px]"
                  style="background: var(--color-surface); border: 1px solid var(--color-border); box-shadow: 0 8px 20px rgba(0,0,0,0.12)"
                >
                  <button
                    v-for="cat in categoryList"
                    :key="cat.value"
                    class="w-full text-left text-xs px-3 py-1.5 transition hover:opacity-70"
                    style="color: var(--color-text); background: transparent"
                    @click="setCategory(item, cat.value)"
                  >
                    {{ cat.emoji }} {{ cat.label }}
                  </button>
                  <button
                    v-if="item.category"
                    class="w-full text-left text-xs px-3 py-1.5 transition hover:opacity-70"
                    style="color: var(--color-text-muted); background: transparent"
                    @click="setCategory(item, null)"
                  >
                    Clear tag
                  </button>
                </div>
              </div>

              <!-- Delete -->
              <button
                class="p-1 rounded-lg shrink-0 transition opacity-0 group-hover:opacity-100"
                style="color: #e07070"
                title="Delete item"
                @click="deleteItem(item)"
              >
                <svg xmlns="http://www.w3.org/2000/svg" width="13" height="13" viewBox="0 0 24 24"
                     fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                  <polyline points="3 6 5 6 21 6"/>
                  <path d="M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6"/>
                  <path d="M10 11v6"/><path d="M14 11v6"/>
                  <path d="M9 6V4a1 1 0 0 1 1-1h4a1 1 0 0 1 1 1v2"/>
                </svg>
              </button>
            </div>
          </template>
        </draggable>

        <!-- Inline add row (pinned at the bottom) -->
        <div class="flex items-center gap-2 mt-2 px-2 -mx-2">
          <div class="w-3 shrink-0" />
          <div
            class="w-[18px] h-[18px] rounded-full shrink-0"
            style="border: 1.5px dashed var(--color-border)"
          />
          <input
            ref="addInputEl"
            v-model="newItemTitle"
            type="text"
            placeholder="Add an item…"
            class="flex-1 min-w-0 text-sm rounded-md px-2 py-1 outline-none bg-transparent"
            style="color: var(--color-text); border: 1px solid transparent"
            @keydown.enter.prevent="submitNewItem"
            @focus="checklistError = ''"
          />
        </div>

        <!-- Click-away backdrop for the category menu -->
        <div
          v-if="categoryMenuFor"
          class="fixed inset-0 z-10"
          @click="categoryMenuFor = null"
        />
      </div>
    </div>

    <!-- Itinerary section -->
    <div>
      <div class="flex items-center justify-between mb-4">
        <h2 class="text-xs font-semibold uppercase tracking-wider" style="color: var(--color-text-muted)">
          Itinerary by day
        </h2>
        <div class="flex items-center gap-2">
          <button
            v-if="trip.days.length"
            class="text-xs font-medium px-3 py-1.5 rounded-lg transition hover:opacity-70"
            style="color: var(--color-text-muted)"
            @click="toggleAllDays"
          >
            {{ anyDayExpanded ? 'Collapse all' : 'Expand all' }}
          </button>
          <button
            class="text-xs font-medium px-3 py-1.5 rounded-lg transition"
            style="border: 0.5px dashed var(--color-primary); color: var(--color-primary-dark); background: var(--color-surface)"
            @click="tripStore.addDay(props.id)"
          >
            + Add day
          </button>
        </div>
      </div>

      <!-- Error banner -->
      <p v-if="stopOrderError" class="text-xs mb-3" style="color: #e05050">{{ stopOrderError }}</p>

      <!-- Empty: no days -->
      <div
        v-if="trip.days.length === 0"
        class="rounded-xl py-12 flex flex-col items-center gap-3"
        style="border: 1.5px dashed var(--color-border)"
      >
        <span class="text-3xl">🗺️</span>
        <p class="text-sm" style="color: var(--color-text-muted)">No itinerary yet</p>
        <button
          class="text-xs font-medium px-3 py-1.5 rounded-lg transition"
          style="border: 0.5px dashed var(--color-primary); color: var(--color-primary-dark); background: var(--color-surface)"
          @click="tripStore.addDay(props.id)"
        >
          + Add first day
        </button>
      </div>

      <!-- Day cards -->
      <div v-for="day in trip.days" :key="day.number" class="mb-6 group/day">
        <!-- Header: becomes a compact card (and a drop target) while collapsed -->
        <div
          class="relative flex items-center gap-3"
          :class="isDayCollapsed(day.number) ? 'rounded-xl px-5 py-3.5' : 'mb-3'"
          :style="isDayCollapsed(day.number) ? 'background: var(--color-surface); border: 1px solid var(--color-border)' : ''"
        >
          <div class="flex items-center min-w-0">
            <CollapseToggle
              :expanded="!isDayCollapsed(day.number)"
              :controls="`trip-day-${day.number}-body`"
              :label="`day ${day.number}`"
              @click="toggleDay(day.number)"
            />
            <h3
              class="text-xs font-semibold uppercase tracking-wider"
              style="color: var(--color-text-muted)"
            >
              Day {{ day.number }}{{ day.label ? ' — ' + day.label : '' }}
            </h3>
          </div>
          <p
            v-if="isDayCollapsed(day.number)"
            class="ml-auto text-xs font-medium text-right"
            style="color: var(--color-text-muted)"
          >
            {{ daySummary(day) }}
          </p>

          <!-- Collapsed drop target. Its list is a throwaway: onCollapsedDayDrop appends
               the stop to the real day. Ignores the pointer unless a stop is being
               dragged, so the header buttons underneath stay clickable. -->
          <draggable
            v-if="isDayCollapsed(day.number)"
            :list="newDropList()"
            :group="{ name: 'stops', pull: false, put: true }"
            item-key="id"
            class="collapsed-day-drop absolute inset-0 z-10 rounded-xl overflow-hidden"
            :class="{ 'pointer-events-none': !draggingStop }"
            @change="(e) => onCollapsedDayDrop(day, e)"
          >
            <template #item><div /></template>
          </draggable>

          <button
            class="p-1 rounded-lg transition opacity-0 group-hover/day:opacity-100"
            :class="{ 'ml-auto': !isDayCollapsed(day.number) }"
            style="color: #e07070"
            title="Delete day"
            @click="promptDeleteDay(day.number)"
          >
            <svg xmlns="http://www.w3.org/2000/svg" width="13" height="13" viewBox="0 0 24 24"
                 fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
              <polyline points="3 6 5 6 21 6"/>
              <path d="M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6"/>
              <path d="M10 11v6"/><path d="M14 11v6"/>
              <path d="M9 6V4a1 1 0 0 1 1-1h4a1 1 0 0 1 1 1v2"/>
            </svg>
          </button>
        </div>

        <div
          v-show="!isDayCollapsed(day.number)"
          :id="`trip-day-${day.number}-body`"
          class="rounded-xl px-5 py-4"
          style="background: var(--color-surface); border: 1px solid var(--color-border)"
        >
          <!-- Stops (draggable — shared group lets stops move between days) -->
          <draggable
            :list="day.stops"
            :group="'stops'"
            item-key="id"
            handle=".drag-handle"
            class="space-y-3 mb-4"
            :class="{ 'min-h-[3rem] rounded-lg flex items-center justify-center': day.stops.length === 0 }"
            :style="day.stops.length === 0 ? 'border: 1px dashed var(--color-border)' : ''"
            @start="onStopDragStart"
            @end="draggingStop = false"
            @change="(e) => onStopChange(day, e)"
          >
            <template v-if="day.stops.length === 0" #header>
              <p class="text-xs" style="color: var(--color-text-muted)">No stops yet — drag one here</p>
            </template>
            <template #item="{ element: stop }">
              <div
                class="flex items-start gap-3 group rounded-lg px-2 py-1 -mx-2 transition"
              >
                <!-- Drag handle -->
                <div
                  class="drag-handle self-center cursor-grab opacity-50 group-hover:opacity-100 group-focus-within:opacity-100 transition-opacity shrink-0 p-1.5 -m-1.5"
                  style="color: var(--color-text-muted); touch-action: none"
                >
                  <svg xmlns="http://www.w3.org/2000/svg" width="12" height="12" viewBox="0 0 24 24" fill="currentColor">
                    <circle cx="9" cy="6" r="2"/><circle cx="15" cy="6" r="2"/>
                    <circle cx="9" cy="12" r="2"/><circle cx="15" cy="12" r="2"/>
                    <circle cx="9" cy="18" r="2"/><circle cx="15" cy="18" r="2"/>
                  </svg>
                </div>
                <div
                  class="w-8 h-8 rounded-lg flex items-center justify-center text-base shrink-0"
                  :style="stopBgStyle[stop.type]"
                >
                  {{ typeEmoji[stop.type] }}
                </div>
                <div class="flex-1 min-w-0">
                  <div class="flex items-center justify-between">
                    <p class="text-sm font-medium" style="color: var(--color-text)">{{ stop.place }}</p>
                    <p v-if="stop.time" class="text-xs ml-3 shrink-0" style="color: var(--color-text-muted)">{{ stop.time }}</p>
                  </div>
                  <p v-if="stop.address" class="text-xs mt-0.5" style="color: var(--color-text-muted)">{{ stop.address }}</p>
                  <p v-if="stop.cost" class="text-xs mt-1 font-medium" style="color: var(--color-primary)">{{ stop.cost }}</p>
                </div>
                <!-- Edit / Delete buttons -->
                <div class="flex gap-1 shrink-0 opacity-0 group-hover:opacity-100 transition-opacity">
                  <button
                    class="p-1.5 rounded-lg transition"
                    style="color: var(--color-text-muted); background: var(--color-bg)"
                    title="Edit stop"
                    @click="openEditStop(day.number, stop)"
                  >
                    <svg xmlns="http://www.w3.org/2000/svg" width="13" height="13" viewBox="0 0 24 24"
                         fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                      <path d="M11 4H4a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-7"/>
                      <path d="M18.5 2.5a2.121 2.121 0 0 1 3 3L12 15l-4 1 1-4 9.5-9.5z"/>
                    </svg>
                  </button>
                  <button
                    class="p-1.5 rounded-lg transition"
                    style="color: #e07070; background: var(--color-bg)"
                    title="Delete stop"
                    @click="promptDeleteStop(day.number, stop.id)"
                  >
                    <svg xmlns="http://www.w3.org/2000/svg" width="13" height="13" viewBox="0 0 24 24"
                         fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
                      <polyline points="3 6 5 6 21 6"/>
                      <path d="M19 6l-1 14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2L5 6"/>
                      <path d="M10 11v6"/><path d="M14 11v6"/>
                      <path d="M9 6V4a1 1 0 0 1 1-1h4a1 1 0 0 1 1 1v2"/>
                    </svg>
                  </button>
                </div>
              </div>
            </template>
          </draggable>

          <!-- Add stop button -->
          <button
            class="text-xs font-medium px-3 py-1.5 rounded-lg transition"
            style="border: 0.5px dashed var(--color-primary); color: var(--color-primary-dark); background: var(--color-bg)"
            @click="openAddStop(day.number)"
          >
            + Add stop
          </button>
        </div>
      </div>
    </div>

    <!-- Add stop dialog -->
    <AddStopDialog
      v-model="showAddStop"
      :trip-id="props.id"
      :day-number="addStopForDay"
    />

    <!-- Edit stop dialog -->
    <AddStopDialog
      v-if="editStopTarget"
      v-model="showEditStop"
      :trip-id="props.id"
      :day-number="editStopTarget.dayNumber"
      :stop-id="editStopTarget.stop.id"
      :initial-stop="editStopTarget.stop"
    />

    <!-- Delete stop confirm -->
    <DeleteConfirmDialog
      v-model="showDeleteStop"
      title="Delete this stop?"
      @confirm="confirmDeleteStop"
    />

    <!-- Delete day confirm -->
    <DeleteConfirmDialog
      v-model="showDeleteDay"
      title="Delete this day and all its stops?"
      @confirm="confirmDeleteDay"
    />

    <!-- Discard confirm -->
    <DiscardConfirmDialog v-model="showDiscardDialog" @confirm="confirmDiscard" />

  </div>

  <div v-else class="text-center py-20" style="color: var(--color-text-muted)">
    Trip not found.
  </div>
</template>

<script setup>
import { ref, reactive, computed, nextTick, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import dayjs from 'dayjs'
import draggable from 'vuedraggable'
import { useTripStore, CHECKLIST_CATEGORIES } from '@/stores/trip'
import { useTripCollapse } from '@/composables/useTripCollapse'
import CollapseToggle from '@/components/CollapseToggle.vue'
import AddStopDialog from '@/components/AddStopDialog.vue'
import DeleteConfirmDialog from '@/components/DeleteConfirmDialog.vue'
import DiscardConfirmDialog from '@/components/DiscardConfirmDialog.vue'

const props = defineProps({ id: { type: String, required: true } })

const router = useRouter()
const tripStore = useTripStore()
const trip = computed(() => tripStore.getById(props.id))

// Deep-linking / full reload lands here with an empty store — load the trips once.
onMounted(() => {
  if (!trip.value && !tripStore.loading) tripStore.fetchAll()
})

// ── Collapsible sections ──────────────────────────────────────────────────────
const {
  budgetCollapsed, checklistCollapsed, toggleBudget, toggleChecklist,
  isDayCollapsed, anyDayExpanded, toggleDay, toggleAllDays, forgetDay,
} = useTripCollapse(() => props.id, () => trip.value)

const formatCost = (amount) => `${amount.toLocaleString()} ${trip.value?.currency || 'VND'}`
const dayCost = (day) => day.stops.reduce((sum, stop) => sum + (stop.raw_cost || 0), 0)

function daySummary(day) {
  const count = `${day.stops.length} stop${day.stops.length === 1 ? '' : 's'}`
  const cost = dayCost(day)
  return cost > 0 ? `${count} · ${formatCost(cost)}` : count
}

// ── Constants ─────────────────────────────────────────────────────────────────
const typeEmoji = { hotel: '🏨', flight: '✈️', food: '🍜', activity: '🎯' }
const stopBgStyle = {
  hotel:    'background: rgba(201,169,110,0.12)',
  flight:   'background: rgba(59,130,246,0.1)',
  food:     'background: rgba(120,160,80,0.12)',
  activity: 'background: rgba(201,169,110,0.08)',
}
const statusBadgeStyle = {
  planning:  'background: rgba(201,169,110,0.2);  color: var(--color-primary)',
  confirmed: 'background: rgba(34,197,94,0.15);   color: #16a34a',
  ongoing:   'background: rgba(59,130,246,0.15);  color: #2563eb',
  done:      'background: rgba(156,163,175,0.25); color: #9ca3af',
}
const statusEmoji = { planning: '📋', confirmed: '✅', ongoing: '🚀', done: '🏁' }
const statusActiveStyle  = 'background: rgba(201,169,110,0.2); border: 1.5px solid var(--color-primary); color: var(--color-primary)'
const statusDefaultStyle = 'background: var(--color-bg); border: 1.5px solid var(--color-border); color: var(--color-text-muted)'
const fieldStyle = (focused) =>
  `background: var(--color-bg); border: 1px solid ${focused ? 'var(--color-primary)' : 'var(--color-border)'}; color: var(--color-text)`

// ── Edit mode ─────────────────────────────────────────────────────────────────
const isEditing = ref(false)
const saving = ref(false)
const focusedField = ref(null)
const showDiscardDialog = ref(false)
const budgetDisplay = ref('')

const form = reactive({
  name: '', start_date: '', end_date: '', status: 'planning',
  raw_budget: null, currency: 'VND', notes: '',
})

function formatBudget(val, currency) {
  if (val == null || val === '') return ''
  const decimals = (currency === 'USD' || currency === 'EUR') ? 2 : 0
  return new Intl.NumberFormat('en-US', {
    minimumFractionDigits: decimals,
    maximumFractionDigits: decimals,
  }).format(val)
}

function onBudgetFocus() {
  focusedField.value = 'raw_budget'
  budgetDisplay.value = form.raw_budget != null ? String(form.raw_budget) : ''
}

function onBudgetInput(e) {
  e.target.value = e.target.value.replace(/[^0-9.]/g, '')
  budgetDisplay.value = e.target.value
}

function onBudgetBlur() {
  focusedField.value = null
  const num = parseFloat(budgetDisplay.value)
  if (!isNaN(num) && num >= 0) {
    form.raw_budget = num
    budgetDisplay.value = formatBudget(num, form.currency)
  } else {
    form.raw_budget = null
    budgetDisplay.value = ''
  }
}

function reformatBudget() {
  if (form.raw_budget != null) {
    budgetDisplay.value = formatBudget(form.raw_budget, form.currency)
  }
}

function startEdit() {
  const t = trip.value
  form.name       = t.name       || ''
  form.start_date = t.start_date || ''
  form.end_date   = t.end_date   || ''
  form.status     = t.status     || 'planning'
  form.raw_budget = t.raw_budget != null ? t.raw_budget : null
  form.currency   = t.currency   || 'VND'
  form.notes      = t.notes      || ''
  budgetDisplay.value = formatBudget(form.raw_budget, form.currency)
  isEditing.value = true
}

function hasChanges() {
  const t = trip.value
  return (
    form.name       !== (t.name       || '') ||
    form.start_date !== (t.start_date || '') ||
    form.end_date   !== (t.end_date   || '') ||
    form.status     !== (t.status     || 'planning') ||
    String(form.raw_budget) !== String(t.raw_budget ?? '') ||
    form.currency   !== (t.currency   || 'VND') ||
    form.notes      !== (t.notes      || '')
  )
}

function cancelEdit() {
  if (hasChanges()) {
    showDiscardDialog.value = true
  } else {
    isEditing.value = false
    focusedField.value = null
  }
}

function confirmDiscard() {
  isEditing.value = false
  focusedField.value = null
}

async function saveEdit() {
  if (!form.name.trim()) return
  saving.value = true
  try {
    await tripStore.update(props.id, {
      name:       form.name.trim(),
      start_date: form.start_date || null,
      end_date:   form.end_date   || null,
      status:     form.status,
      raw_budget: form.raw_budget !== '' ? Number(form.raw_budget) : null,
      currency:   form.currency,
      notes:      form.notes.trim() || null,
    })
    isEditing.value = false
    focusedField.value = null
  } finally {
    saving.value = false
  }
}

function handleBack() {
  if (isEditing.value && hasChanges()) {
    showDiscardDialog.value = true
  } else {
    router.push('/trips')
  }
}

// ── Budget tracking ───────────────────────────────────────────────────────────
const totalSpent = computed(() => {
  if (!trip.value) return 0
  return trip.value.days.reduce((sum, day) => sum + dayCost(day), 0)
})

const budgetPct = computed(() => {
  if (!trip.value?.raw_budget || trip.value.raw_budget === 0) return 0
  return Math.round((totalSpent.value / trip.value.raw_budget) * 100)
})

const overBudget = computed(() => budgetPct.value > 100)

// ── Add stop ──────────────────────────────────────────────────────────────────
const showAddStop = ref(false)
const addStopForDay = ref(1)

function openAddStop(dayNumber) {
  addStopForDay.value = dayNumber
  showAddStop.value = true
}

// ── Reorder stops (drag, including cross-day) ───────────────────────────────────
const stopOrderError = ref('')
const stopOrderBeforeDrag = ref(null)
const draggingStop = ref(false)

function onStopDragStart() {
  draggingStop.value = true
  captureStopOrder()
}

// Snapshot every day up front: a cross-day drag touches two days, and a failure
// must revert both to their pre-drag state.
function captureStopOrder() {
  stopOrderBeforeDrag.value = (trip.value?.days || [])
    .map(d => ({ number: d.number, stops: [...d.stops] }))
}

// vuedraggable emits `moved` for an in-day reorder and `added` on the day a stop
// was dropped into; `removed` fires on the source day, which the backend recompacts.
function onStopChange(day, evt) {
  if (evt.moved || evt.added) persistStopOrder(day)
}

// A call, not an inline `[]`: production builds treat a literal as constant and never
// replace it, so vuedraggable's splice would leave the dropped stop in the target.
const newDropList = () => []

// By the time `change` fires the stop has already left its source day.
function onCollapsedDayDrop(day, evt) {
  if (!evt.added) return
  day.stops.push(evt.added.element)
  persistStopOrder(day)
}

async function persistStopOrder(day) {
  stopOrderError.value = ''
  try {
    await tripStore.persistStopOrder(
      props.id, day.number, day.stops.map(s => s.id), stopOrderBeforeDrag.value,
    )
  } catch (e) {
    stopOrderError.value = e?.message || 'Something went wrong. Please try again.'
  } finally {
    stopOrderBeforeDrag.value = null
  }
}

// ── Edit / delete stop ────────────────────────────────────────────────────────
const showEditStop = ref(false)
const editStopTarget = ref(null)

const showDeleteStop = ref(false)
const deleteStopTarget = ref(null)

function openEditStop(dayNumber, stop) {
  editStopTarget.value = { dayNumber, stop }
  showEditStop.value = true
}

function promptDeleteStop(dayNumber, stopId) {
  deleteStopTarget.value = { dayNumber, stopId }
  showDeleteStop.value = true
}

function confirmDeleteStop() {
  if (!deleteStopTarget.value) return
  tripStore.removeStop(props.id, deleteStopTarget.value.dayNumber, deleteStopTarget.value.stopId)
  deleteStopTarget.value = null
}

// ── Delete day ────────────────────────────────────────────────────────────────
const showDeleteDay = ref(false)
const deleteDayTarget = ref(null)

function promptDeleteDay(dayNumber) {
  deleteDayTarget.value = dayNumber
  showDeleteDay.value = true
}

function confirmDeleteDay() {
  if (deleteDayTarget.value == null) return
  forgetDay(deleteDayTarget.value)
  tripStore.removeDay(props.id, deleteDayTarget.value)
  deleteDayTarget.value = null
}

// ── Preparation checklist ─────────────────────────────────────────────────────
const categoryMeta = {
  documents: { emoji: '📄', label: 'Documents' },
  packing:   { emoji: '🧳', label: 'Packing'   },
  booking:   { emoji: '🎫', label: 'Bookings'  },
  money:     { emoji: '💰', label: 'Money'     },
}
const categoryList = CHECKLIST_CATEGORIES.map(value => ({ value, ...categoryMeta[value] }))
// Defensive: never crash on a category the UI doesn't know about.
const chipFor = (value) => categoryMeta[value] || { emoji: '🏷️', label: value }

const checklist = computed(() => trip.value?.checklist || [])
const preparedDone = computed(() => checklist.value.filter(i => i.is_done).length)
const preparedPct = computed(() =>
  checklist.value.length ? Math.round((preparedDone.value / checklist.value.length) * 100) : 0
)

const checklistError = ref('')
const newItemTitle = ref('')
const addInputEl = ref(null)
const seedingCategory = ref(null)
const editingItemId = ref(null)
const editingTitle = ref('')
const editInputEl = ref(null)
function setEditInputEl(el) { if (el) editInputEl.value = el }
const categoryMenuFor = ref(null)
const orderBeforeDrag = ref(null)

function reportChecklistError(e) {
  checklistError.value = e?.message || 'Something went wrong. Please try again.'
  // The message is in the collapsible body: a late failure must not go unseen.
  if (checklistCollapsed.value) toggleChecklist()
}

async function submitNewItem() {
  const title = newItemTitle.value.trim()
  if (!title) return                       // whitespace-only → no request
  checklistError.value = ''
  if (title.length > 255) {
    checklistError.value = 'Keep it under 255 characters.'
    return
  }
  newItemTitle.value = ''
  try {
    await tripStore.addChecklistItem(props.id, title)
  } catch (e) {
    newItemTitle.value = title
    reportChecklistError(e)
  } finally {
    // keep focus so several items can be added in a row
    await nextTick()
    addInputEl.value?.focus()
  }
}

async function seedTemplate(category) {
  checklistError.value = ''
  seedingCategory.value = category
  try {
    await tripStore.seedChecklistTemplate(props.id, category)
  } catch (e) {
    reportChecklistError(e)
  } finally {
    seedingCategory.value = null
  }
}

async function toggleItem(item) {
  checklistError.value = ''
  try {
    await tripStore.toggleChecklistItem(props.id, item.id)
  } catch (e) {
    reportChecklistError(e)
  }
}

async function deleteItem(item) {
  checklistError.value = ''
  try {
    await tripStore.removeChecklistItem(props.id, item.id)
  } catch (e) {
    reportChecklistError(e)
  }
}

async function startItemEdit(item) {
  checklistError.value = ''
  editingItemId.value = item.id
  editingTitle.value = item.title
  await nextTick()
  editInputEl.value?.focus()
  editInputEl.value?.select()
}

function cancelItemEdit() {
  editingItemId.value = null
  editingTitle.value = ''
}

async function commitEdit(item) {
  if (editingItemId.value !== item.id) return
  const title = editingTitle.value.trim()
  cancelItemEdit()
  if (!title || title === item.title) return
  try {
    await tripStore.updateChecklistTitle(props.id, item.id, title)
  } catch (e) {
    reportChecklistError(e)
  }
}

function openCategoryMenu(itemId) {
  categoryMenuFor.value = categoryMenuFor.value === itemId ? null : itemId
}

async function setCategory(item, category) {
  categoryMenuFor.value = null
  checklistError.value = ''
  try {
    await tripStore.updateChecklistCategory(props.id, item.id, category)
  } catch (e) {
    reportChecklistError(e)
  }
}

function captureChecklistOrder() {
  orderBeforeDrag.value = [...checklist.value]
}

async function persistChecklistOrder() {
  checklistError.value = ''
  try {
    await tripStore.persistChecklistOrder(props.id, checklist.value, orderBeforeDrag.value)
  } catch (e) {
    reportChecklistError(e)
  } finally {
    orderBeforeDrag.value = null
  }
}
</script>

<style>
/* The dragged row is parked inside the drop target; show a highlight instead of it. */
.collapsed-day-drop > * { opacity: 0; }
.collapsed-day-drop:has(> *) { outline: 2px dashed var(--color-primary); outline-offset: -2px; }
</style>
