package com.equilux.benchmark

import androidx.benchmark.perfetto.ExperimentalPerfettoCaptureApi
import androidx.benchmark.perfetto.PerfettoConfig

@OptIn(ExperimentalPerfettoCaptureApi::class)
internal val EquiluxPerfettoConfig: PerfettoConfig = PerfettoConfig.Text(
    """
    buffers { size_kb: 32768 fill_policy: RING_BUFFER }
    buffers { size_kb: 4096 fill_policy: RING_BUFFER }
    data_sources {
      config {
        name: "linux.ftrace"
        target_buffer: 0
        ftrace_config {
          ftrace_events: "task/task_newtask"
          ftrace_events: "task/task_rename"
          ftrace_events: "sched/sched_process_exit"
          ftrace_events: "sched/sched_process_free"
          ftrace_events: "mm_event/mm_event_record"
          ftrace_events: "kmem/rss_stat"
          ftrace_events: "kmem/ion_heap_shrink"
          ftrace_events: "kmem/ion_heap_grow"
          ftrace_events: "ion/ion_stat"
          ftrace_events: "oom/oom_score_adj_update"
          ftrace_events: "disk"
          ftrace_events: "ufs/ufshcd_clk_gating"
          ftrace_events: "lowmemorykiller/lowmemory_kill"
          atrace_categories: "am"
          atrace_categories: "aidl"
          atrace_categories: "audio"
          atrace_categories: "binder_driver"
          atrace_categories: "camera"
          atrace_categories: "dalvik"
          atrace_categories: "freq"
          atrace_categories: "gfx"
          atrace_categories: "hal"
          atrace_categories: "idle"
          atrace_categories: "input"
          atrace_categories: "memreclaim"
          atrace_categories: "power"
          atrace_categories: "res"
          atrace_categories: "sched"
          atrace_categories: "sync"
          atrace_categories: "view"
          atrace_categories: "wm"
          atrace_apps: "*"
          compact_sched { enabled: true }
        }
      }
    }
    data_sources {
      config {
        name: "linux.process_stats"
        target_buffer: 1
        process_stats_config {
          proc_stats_poll_ms: 10000
          scan_all_processes_on_start: true
        }
      }
    }
    data_sources { config { name: "android.packages_list" target_buffer: 1 } }
    data_sources { config { name: "android.surfaceflinger.frame" target_buffer: 1 } }
    data_sources { config { name: "android.surfaceflinger.frametimeline" target_buffer: 1 } }
    write_into_file: true
    file_write_period_ms: 2500
    flush_period_ms: 5000
    data_source_stop_timeout_ms: 2500
    """.trimIndent(),
)
