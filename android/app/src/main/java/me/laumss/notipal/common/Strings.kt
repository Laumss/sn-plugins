package me.laumss.notipal.common

import java.util.Locale

   
                                                              
                                      
   
object Strings {

                                                   
    @Volatile
    var locale: String = ""
        set(value) {
            field = value.lowercase()
        }

    private val isZh: Boolean
        get() {
            val override = locale
            if (override.isNotEmpty()) return override.startsWith("zh")
            return Locale.getDefault().language.startsWith("zh")
        }

                                                              
    private val variant: String?
        get() {
            val loc = locale.ifEmpty { Locale.getDefault().toLanguageTag().lowercase() }
            return when {
                loc.startsWith("ja") -> "ja"
                loc.startsWith("zh") && listOf("tw", "hk", "mo", "hant").any { it in loc } -> "zh-tw"
                else -> null
            }
        }

    private val MORE = mapOf(
        "ja" to mapOf(
            "relay_new_chat" to "新しいチャット",
            "relay_tool_mode" to "テキスト / 数式",
            "ai_mode_text" to "投げ縄で質問：テキストとして認識",
            "ai_mode_formula" to "投げ縄で質問：画像を送ってAIが数式を読む",
            "config_sec_textbox" to "挿入するテキストボックス",
            "config_textbox_size" to "文字サイズ",
            "config_textbox_font" to "フォント",
            "config_textbox_change" to "変更",
            "config_textbox_font_default" to "標準フォント",
            "config_textbox_font_none" to "%s にフォントファイル（.ttf / .otf）がありません",
            "initial_permissions_required" to "Notipalにはファイルの読み書き、削除、ネットワークの権限が必要です。各項目で「常に許可」を選んでから、もう一度Notipalをタップしてください。",
        ),
        "zh-tw" to mapOf(
            "relay_new_chat" to "新對話",
            "relay_tool_mode" to "文字 / 公式",
            "ai_mode_text" to "圈選提問：辨識成文字",
            "ai_mode_formula" to "圈選提問：傳圖給 AI 讀公式",
            "config_sec_textbox" to "插入的文字方塊",
            "config_textbox_size" to "字級",
            "config_textbox_font" to "字型",
            "config_textbox_change" to "更換",
            "config_textbox_font_default" to "預設字型",
            "config_textbox_font_none" to "%s 裡沒有字型檔（.ttf / .otf）",
            "initial_permissions_required" to "Notipal 需要檔案讀寫、刪除和網路權限。請為每項權限選擇「始終允許」，完成後再次點擊 Notipal。",
        ),
    )

    private val STRINGS = mapOf(

        "airrelay_pair_request" to ("发现 %s（%s）的 AI 服务，是否连接？" to "Found AI server %s (%s). Connect?"),
        "airrelay_auth_unsupported" to ("%s 开启了身份验证，AIRelay 无法连接。请在该设备的 Web 服务器设置中关闭「启用身份验证」。" to "%s has authentication enabled; AIRelay can't connect. Turn off \"Enable authentication\" in its web server settings."),
                                                 
        "airrelay_web_offer"        to ("没有连上 RikkaHub。改用网页模式？页面在手机或电脑的浏览器里打开，稳定性比 RikkaHub 差。"
                                        to "RikkaHub is not reachable. Use the web page instead? It runs in a phone or computer browser and is less reliable than RikkaHub."),
        "airrelay_web_offer_switch" to ("切换" to "Switch"),
        "airrelay_web_offer_keep"   to ("以后也用网页模式吗？" to "Use the web page from now on?"),
        "airrelay_web_once"         to ("仅本次" to "Just this time"),
        "airrelay_web_always"       to ("以后都用" to "From now on"),
        "airrelay_web_no_page"      to ("网页未连接" to "Web page not connected"),
        "airrelay_web_page_connected" to ("网页已连接" to "Web page connected"),
        "airrelay_web_reply_failed" to ("网页没有答上来：%s" to "The web page could not answer: %s"),
        "airrelay_web_job_expired"  to ("网页断开后没有再连上" to "the web page went away and did not come back"),
        "airrelay_web_no_chat_model" to ("网页已连接，但还没配好对话模型，请在网页的设置里选" to "Web page connected, but no chat model is set up; choose one in the page's settings"),
        "airrelay_web_job_no_model" to ("网页还没配好对话模型" to "the web page has no chat model set up"),
        "airrelay_web_job_stalled"  to ("网页没有再报告进度，生成中断" to "the web page stopped reporting, generation was cut off"),
        "translate_not_ready"       to ("翻译未就绪：网页未连接，或没有选翻译模型。" to "Translation not ready: no web page connected, or no translation model chosen."),

        "image_panel_title"  to ("插入图片" to "Insert Image"),
        "close"              to ("关闭" to "Close"),
                                  
        "picker_recent"      to ("最近" to "Recent"),
        "picker_shots"       to ("截图" to "Screenshots"),
        "picker_received"    to ("LocalSend" to "LocalSend"),
        "picker_folders"     to ("文件夹" to "Folders"),
        "picker_clear"       to ("清空" to "Clear"),
        "picker_selected"    to ("已选 %d 张" to "%d picked"),
        "picker_delete_again" to ("再点一次删除" to "Tap again to delete"),
        "picker_trash"       to ("回收站" to "Trash"),
        "picker_deleted_at"  to ("删除于 %s" to "Deleted %s"),
        "picker_restore"     to ("恢复" to "Restore"),
        "picker_restore_failed" to ("有图片没能恢复" to "Some images could not be restored"),
        "picker_purge"       to ("永久删除" to "Delete forever"),
        "picker_purge_again" to ("再点一次永久删除" to "Tap again to delete forever"),
        "picker_purge_all"   to ("全部清除" to "Empty trash"),
        "picker_purge_all_again" to ("再点一次清空回收站" to "Tap again to empty the trash"),
        "picker_delete_failed" to ("有图片没删掉，可能是这个文件夹不让改" to "Some images could not be deleted; the folder may be read-only"),
        "picker_queued"      to ("待插入" to "Queued"),
                                                  
        "picker_empty_recent_title" to ("暂无图片" to "No Images Yet"),
        "picker_empty_recent_desc" to ("文档截图、LocalSend 收到的图片和系统截图会显示在这里" to "Doc screenshots, images from LocalSend and screenshots will appear here."),
        "picker_empty_shots_title" to ("暂无文档截图" to "No Doc Screenshots Yet"),
        "picker_empty_shots_desc" to ("在文档里用截图工具截取后会显示在这里" to "Screenshots you take in a document will appear here."),
        "picker_empty_received_title" to ("暂无收到的图片" to "No Received Images"),
        "picker_empty_received_desc" to ("其他设备用 LocalSend 发来的图片会显示在这里" to "Images sent here over LocalSend will appear here."),
        "picker_empty_folder_title" to ("这个文件夹没有图片" to "No Images in This Folder"),
        "picker_empty_folder_desc" to ("这里只列出图片和子文件夹" to "Only images and folders are listed."),
        "picker_empty_trash_title" to ("回收站是空的" to "Trash Is Empty"),
        "picker_empty_trash_desc" to ("删掉的图片会在这里保留 30 天" to "Deleted images stay here for 30 days."),
        "picker_read_blocked_title" to ("无法读取这个文件夹" to "Can't Read This Folder"),
        "cropper_title"      to ("裁剪图片" to "Crop Image"),
        "crop_and_insert"    to ("裁剪并插入" to "Crop & Insert"),
        "cancel"             to ("取消" to "Cancel"),
        "file_read_permission_needed" to ("需要授予 Notipal 文件读取权限，请在弹窗中允许后重试"
                                 to "Notipal needs file read permission. Allow it in the dialog, then retry."),
        "file_write_permission_needed" to ("需要授予 Notipal 文件写入权限，请在弹窗中允许后重试"
                                  to "Notipal needs file write permission. Allow it in the dialog, then retry."),
        "mosaic_permission_needed" to ("Mosaic 需要文件读写权限才能接收截图，请在设置中允许后重试"
                                   to "Mosaic needs file read/write permission to receive captures. Allow it in Settings, then retry."),
        "mosaic_plugin_needed" to ("请先安装 Mosaic 插件，再使用此功能"
                                   to "Install the Mosaic plugin before using this feature."),
        "mosaic_permission_request" to ("Mosaic 需要访问共享截图目录，请允许文件读写权限"
                                   to "Mosaic needs access to the shared capture folder. Allow file read/write permission."),
        "open_settings" to ("打开设置" to "Open Settings"),
                                                                
        "initial_permissions_required" to ("Notipal 需要文件读写、删除和网络权限。请为每项权限选择“始终允许”，完成后再次点击 Notipal。"
                                   to "Notipal requires permanent file read/write/delete and network access. Select Always allow for every permission, then tap Notipal again."),

        "doc_panel_title"    to ("插入文档链接" to "Insert Doc Link"),
        "doc_insert_link"    to ("链接文档" to "Insert Link"),
        "doc_no_files"       to ("此目录没有文档文件" to "No document files in this directory"),
        "picker_back"        to ("返回" to "Back"),
        "picker_select"      to ("选择" to "Select"),
        "picker_file_default" to ("此目录没有可选文件" to "No selectable files in this directory"),
        "picker_empty_folder" to ("此目录为空" to "This directory is empty"),
        "picker_loading_files" to ("正在列出文件…" to "Listing files…"),

        "send_title"         to ("发送到设备" to "Send to Device"),
        "peers_none"         to ("未发现设备。请确保对方已打开 LocalSend。"
                                 to "No peers found. Make sure LocalSend is open on the other device."),
        "send_content"       to ("发送内容" to "Content"),
        "send_devices"       to ("发送到" to "Send to"),
        "send_btn"           to ("发送" to "Send"),
        "send_btn_count"     to ("发送 %d 项" to "Send %d items"),
        "send_item_text"     to ("文本 · %d 字" to "Text · %d chars"),
        "send_item_image"    to ("图片" to "Image"),
        "send_item_image_n"  to ("图片 %d" to "Image %d"),
        "send_item_link"     to ("网址" to "Link"),
        "send_nothing"       to ("没有可发送的内容" to "Nothing to send"),
        "send_default_hint"  to ("长按设备设为默认，以后单张图片或文本会直接发给它"
                                 to "Long-press a device to make it default; single images or text then go straight to it"),
        "send_rejected"      to ("对方拒绝了接收" to "The receiver declined"),
        "send_err_connect"   to ("连不上该设备，请确认对方已打开 LocalSend 且在同一网络"
                                 to "Can't reach this device. Make sure LocalSend is open on the same network."),
        "send_err_missing"   to ("要发送的文件已不存在" to "The file to send no longer exists"),
        "sending"            to ("发送中..." to "Sending..."),
        "sending_progress"   to ("发送中 %d/%d..." to "Sending %d/%d..."),
        "peers_scanning_short" to ("扫描中..." to "Scanning..."),
        "sync_clipboard_desc" to ("把剪贴板里的内容同步到对方的 Notipal" to "Sync clipboard items to Notipal on the other device"),
        "send_success"       to ("发送成功" to "Sent successfully"),
        "send_failed"        to ("发送失败" to "Send failed"),
        "sync_clipboard_btn" to ("同步剪贴板" to "Sync Clipboard"),
        "sync_packaging"     to ("正在打包剪贴板..." to "Packaging clipboard..."),
        "sync_clipboard_empty" to ("剪贴板为空" to "Clipboard is empty"),
        "sync_clipboard_ask" to ("是否接受来自 %s 的剪贴板？" to "Accept clipboard from %s?"),
        "sync_clipboard_ok"  to ("剪贴板已同步" to "Clipboard synced"),
        "sync_waiting"       to ("等待对方确认…" to "Waiting for confirmation…"),
        "sync_rejected"      to ("对方拒绝了同步请求" to "Sync request rejected"),
        "image_send_rejected" to ("对方拒绝了图片接收" to "The receiver rejected the image"),
        "image_receive_ask" to ("检测到 %s 传来一张图片" to "An image is arriving from %s"),
        "image_receive_more" to ("其他选项" to "More options"),
        "image_receive_insert_now" to ("直接插入" to "Insert now"),
        "image_receive_keep_ask" to ("接收图片后保留在收件箱，便于后续手动插入" to "Keep the image in Inbox for manual insertion"),
        "image_receive_reject" to ("拒绝接收" to "Reject"),
        "extracting"         to ("正在提取套索内容..." to "Extracting lasso content..."),
        "preparing_image"    to ("正在准备图片..." to "Preparing image..."),
        "rescan"             to ("重新扫描" to "Rescan"),

        "insert"                 to ("插入" to "Insert"),
        "delete"                 to ("删除" to "Delete"),

        "confirm"                to ("确认" to "Confirm"),

        "multi_select"           to ("选择多项" to "Select Multiple"),

        "long_screenshot"        to ("长截图" to "Stitch"),
        "long_screenshot_active" to ("继续长截图" to "Continue Stitch"),
        "add_to_history"         to ("添加到队列" to "Add to Queue"),
        "added_to_doc_screenshots" to ("已添加到文档截图" to "Added to Doc Screenshots"),
        "send_to_other_devices"  to ("发送到其他设备" to "Send to Other Devices"),
        "insert_next"            to ("下次插入" to "Insert Next"),
        "multi"                  to ("连续" to "Multi"),

        "image_insert_failed" to ("图片插入失败，原图已保留，请重试" to "Image insertion failed. The original was kept. Please retry."),
        "screencap_failed"       to ("截图失败\n\n请手动按 电源+音量下 截图，\n然后重新打开插件。"
                                     to "Could not capture screenshot.\n\nPlease press Power + Volume Down\nto take a screenshot manually,\nthen reopen the plugin."),
        "screenshot_save_failed" to ("截图保存失败，请检查文件权限后重试"
                                     to "Could not save the screenshot. Check file permissions and retry."),
        "mosaic_insert_failed" to ("无法插入 Mosaic 卡片，请检查文件权限后重试"
                                    to "Could not insert the Mosaic card. Check file permissions and retry."),
        "mosaic_note_import" to ("导入整本笔记到 Mosaic" to "Import entire note into Mosaic"),
        "mosaic_note_converting" to ("正在转换" to "Converting"),
        "busy_processing_title" to ("正在处理" to "Processing"),
        "clip_pick_title" to ("保存到剪贴板" to "Save to clipboard"),
        "clip_pick_paste_title" to ("粘贴剪贴板" to "Paste a clipboard"),
        "clip_slot_empty" to ("空" to "Empty"),
        "clip_slot_no_preview" to ("已保存" to "Saved"),
        "clip_view_title" to ("%s 号剪贴板" to "Clipboard %s"),
        "clip_clear_all" to ("清空剪贴板" to "Clear clipboard"),
        "clip_clear_all_ok" to ("清空" to "Clear all"),
        "clip_clear_all_confirm" to ("清空全部 %d 个剪贴板？清空后无法恢复。\n只想清理单个剪贴板，可以长按 Notipal 悬浮窗上对应的剪贴板数字按钮。"
                                      to "Clear all %d clipboards? This cannot be undone.\nTo clear just one, long-press its number button on the Notipal toolbar."),
        "clip_paste_processing" to ("正在粘贴，笔记页内容较多时需要更长时间" to "Pasting. Pages with a lot of content take longer."),
        "mosaic_note_finalizing" to ("正在保存笔记与生成预览：%d%%" to "Saving note and generating previews: %d%%"),
        "mosaic_note_cancelling" to ("正在取消…" to "Cancelling…"),
        "mosaic_note_open_failed" to ("无法打开 Mosaic，请重试" to "Could not open Mosaic. Please try again."),
        "mosaic_note_import_progress" to ("正在导入笔记：第 %d/%d 页" to "Importing note: page %d of %d"),
        "mosaic_note_importing" to ("正在读取整本笔记，完成后在 Mosaic 中打开"
                                    to "Reading the whole note. It opens in Mosaic when done."),
        "mosaic_note_import_failed" to ("无法导入笔记到 Mosaic，请稍后重试"
                                    to "Could not import the note into Mosaic. Try again later."),
        "doc_mosaic_import" to ("导入选中页到 Mosaic" to "Import selected pages into Mosaic"),
        "doc_share_localsend" to ("通过 LocalSend 分享当前文档" to "Share this document via LocalSend"),
        "doc_share_failed" to ("无法读取当前文档" to "Could not read the current document"),
        "doc_share_exporting" to ("正在通过 DocuCraft 生成带批注的 PDF" to "Creating an annotated PDF with DocuCraft"),
        "doc_share_export_failed" to ("带批注的 PDF 生成失败，将发送不含批注的原文档"
                                    to "Could not create the annotated PDF. The original document without annotations will be sent."),
        "doc_share_docucraft_outdated" to ("当前 DocuCraft 版本不支持导出批注，将发送不含批注的原文档，更新后可带批注"
                                    to "This DocuCraft version cannot export annotations. The original document without annotations will be sent."),
        "doc_mosaic_pick_title" to ("选择导入 Mosaic 的页面" to "Choose pages to import into Mosaic"),
        "doc_mosaic_select_all" to ("全选" to "Select all"),
        "page_picker_invert" to ("反选" to "Invert"),
        "doc_mosaic_selection_count" to ("%d / %d" to "%d / %d"),
        "doc_mosaic_page_current" to ("%d (当前)" to "%d (current)"),
        "doc_mosaic_pages_label" to ("第 %s 页" to "Pages %s"),
        "doc_mosaic_pdf_only" to ("只能导入 PDF 文档的页面" to "Only pages of PDF documents can be imported."),
        "mosaic_board_import" to ("新建 Mosaic 白板" to "New Mosaic board"),
        "mosaic_board_pick_note" to ("选择笔记" to "Choose a note"),
        "mosaic_board_pick_doc" to ("选择文档" to "Choose a document"),
        "mosaic_board_note_in_doc" to ("文档打开时读不到这本笔记，请打开一篇笔记再新建"
                                   to "This note can't be read while a document is open. Open a note, then try again."),
        "mosaic_board_docucraft_ask" to ("是否打开 DocuCraft 把文档转换成 PDF？转换面板里需要再选一次这份文档。"
                                   to "Open DocuCraft to convert the document to PDF? You'll need to choose the document again in its conversion panel."),
        "mosaic_board_annotations_skipped" to ("有些页的手写批注读不到，这些页只导入了正文。"
                                   to "Handwritten annotations on some pages couldn't be read. Those pages were imported without them."),
        "doc_mosaic_docucraft_ask" to ("是否通过 DocuCraft 插件把当前文档转换成 PDF？"
                                   to "Convert the current document to PDF with the DocuCraft plugin?"),
        "doc_mosaic_docucraft_intro" to ("你可以通过 DocuCraft 插件快捷便利地将文档转成格式可以调节的 PDF。"
                                   to "The DocuCraft plugin can quickly convert documents into PDFs with adjustable layout."),
        "doc_mosaic_open_docucraft" to ("打开 DocuCraft" to "Open DocuCraft"),
        "doc_mosaic_docucraft_open_failed" to ("无法打开 DocuCraft，请从侧边栏手动打开"
                                   to "Couldn't open DocuCraft. Open it from the sidebar instead."),
        "doc_mosaic_importing" to ("正在按 600 DPI 转换选中页，完成后在 Mosaic 中打开"
                                    to "Converting the selected pages at 600 DPI. They open in Mosaic when done."),
        "doc_mosaic_progress" to ("正在转换文档页：%d/%d（600 DPI）" to "Converting page %d of %d (600 DPI)"),
        "doc_mosaic_import_failed" to ("无法导入文档页到 Mosaic，请稍后重试"
                                    to "Could not import the pages into Mosaic. Try again later."),
        "doc_last_page_host_limit" to ("宿主限制：停留在文档最后一页时无法读取该页，请翻到其他页后再试"
                                    to "Host limitation: the last document page cannot be read while it is open. Turn to another page and retry."),
        "screenshot_panel_failed" to ("无法打开截图面板，请检查悬浮窗权限后重试"
                                      to "Could not open the screenshot panel. Check overlay permission and retry."),


        "no_wifi"                to ("未连接 WiFi" to "WiFi is not connected"),
        "peer_default_badge"     to ("默认" to "Default"),
        "config_tab_tools"       to ("工具栏" to "Toolbar"),
        "config_tab_connections" to ("连接" to "Connections"),
        "config_tab_about"       to ("关于与反馈" to "About"),
        "config_sec_localsend"   to ("LocalSend 发送" to "LocalSend"),
        "about_version"          to ("版本 %s" to "Version %s"),
        "about_tagline"          to ("笔记与文档的多功能工具集" to "A versatile toolkit for notes and documents"),
        "about_discord_title"    to ("加入 Discord 社区" to "Join our Discord"),
        "about_discord_desc"     to ("用手机扫码加入，交流用法、反馈问题，第一时间获取更新。"
                                     to "Scan with your phone to join: share tips, report issues and get updates first."),
        "about_feedback_title"   to ("邮件反馈问题" to "Send feedback by email"),
        "about_feedback_desc"    to ("你的反馈将会非常有用。"
                                     to "I’d love to hear your feedback."),
        "about_feedback_subject" to ("反馈" to "feedback"),
        "about_feedback_body"    to ("问题描述：" to "What happened:"),
        "about_log_title"        to ("导出运行日志" to "Export log"),
        "about_log_desc"         to ("保存到 /sdcard/EXPORT，可以把文件发给开发者分析问题"
                                     to "Saves a log file to /sdcard/EXPORT that you can send to the developer"),
        "about_log_export"       to ("导出" to "Export"),
        "about_log_exporting"    to ("导出中…" to "Exporting…"),
        "about_log_saved"        to ("已保存：%s" to "Saved: %s"),
        "about_log_failed"       to ("导出失败：%s" to "Export failed: %s"),
        "config_default_peer"    to ("默认发送设备" to "Default send device"),
        "config_send_hd"         to ("截图发送用高清渲染" to "HD render for screenshot sending"),
        "config_send_hd_off"     to ("关：发送屏幕分辨率的图，点发送后很快出图" to "Off: sends the screen-resolution image, ready right away"),
        "config_send_hd_on"      to ("开：从 600 DPI 高清图裁，更清楚，要等渲染" to "On: crops from the 600 DPI render, sharper but slower"),
        "config_send_hd_enable"  to ("开启" to "Turn on"),
        "config_send_hd_disable" to ("关闭" to "Turn off"),
        "config_default_peer_none" to ("未绑定（在发送面板长按设备可绑定）" to "Not bound (long-press a device in the send panel)"),
        "config_default_peer_unbind" to ("解绑" to "Unbind"),
        "config_airrelay_backend" to ("AI 后端" to "AI backend"),
        "config_airrelay_backend_rikkahub" to ("RikkaHub（手机 App，推荐）" to "RikkaHub (phone app, recommended)"),
        "config_airrelay_backend_web" to ("网页（手机或电脑浏览器）" to "Web page (phone or computer browser)"),
        "config_airrelay_switch" to ("切换" to "Switch"),
        "config_airrelay_web_title" to ("用手机或电脑打开" to "Open on a phone or computer"),
        "config_airrelay_web_desc" to ("扫码，或在浏览器里输入下面的地址。页面要一直开着：建议用电脑浏览器，手机锁屏会中断；电脑休眠或关闭标签页会让正在进行的请求失败。稳定性比 RikkaHub 差。"
                                      to "Scan the code or type the address below into a browser. Keep the page open: a computer browser is recommended, a locked phone interrupts it, and a sleeping computer or a closed tab fails the request in progress. Less reliable than RikkaHub."),
        "config_airrelay_web_no_lan" to ("未连接 Wi-Fi，没有可用地址" to "No Wi-Fi: no address to open"),
        "config_airrelay_web_not_running" to ("服务未启动" to "Server not running"),
        "config_airrelay_web_status" to ("网页连接" to "Web page"),
        "config_airrelay_web_connected" to ("已连接（%d 个页面）" to "Connected (%d page(s))"),
        "config_airrelay_web_connected_no_model" to ("已连接（%d 个页面），还没配好对话模型，请在网页的设置里选" to "Connected (%d page(s)), no chat model set up; choose one in the page's settings"),
        "config_airrelay_web_disconnected" to ("未连接" to "Not connected"),
        "config_airrelay_web_new_link" to ("更换链接" to "New link"),
        "config_airrelay_phone"  to ("AIRelay 手机" to "AIRelay phone"),
        "config_airrelay_none"   to ("未绑定（发现 RikkaHub 时会询问）" to "Not paired (you will be asked when RikkaHub is found)"),
        "config_airrelay_unbind" to ("解除绑定" to "Unpair"),
        "config_airrelay_link"   to ("连接状态" to "Connection"),
        "config_airrelay_link_off" to ("AI中继没开，打开它的窗口时连接" to "AI Relay is off; it connects when its window opens"),
        "config_airrelay_link_unpaired" to ("未绑定，等 RikkaHub 的宣告" to "Not paired, listening for RikkaHub"),
        "config_airrelay_link_searching" to ("正在搜索 RikkaHub…" to "Searching for RikkaHub…"),
        "config_airrelay_link_connected" to ("已连接 %s" to "Connected to %s"),
        "config_airrelay_link_connecting" to ("正在连接 %s…" to "Connecting to %s…"),
        "config_airrelay_link_retry" to ("没连上 %s，%d 秒后重试" to "%s not answering, retrying in %d s"),
        "config_airrelay_link_paused" to ("空闲中，用时自动连接" to "Resting, connects on use"),
        "config_airrelay_search" to ("重新搜索" to "Search again"),
        "config_airrelay_auto_open" to ("收到回复时展开小窗" to "Open the small window on reply"),
        "config_airrelay_phone_follow" to ("打开对话时手机也切过去" to "Show the opened chat on the phone"),
        "config_airrelay_open_way" to ("AIRelay 打开方式" to "AIRelay opens in"),
        "config_airrelay_open_mini" to ("小窗" to "Small window"),
        "config_airrelay_open_full" to ("全屏" to "Full screen"),
        "config_airrelay_translucent" to ("AIRelay 内容透明度" to "AIRelay content translucency"),
        "btn_cancel"             to ("取消" to "Cancel"),
        "btn_confirm"            to ("确定" to "OK"),
        "text_recv_ask"          to ("收到文本，已添加到剪贴板。是否打开文本接收悬浮窗并放入这段文本？" to "Text received and added to the clipboard. Open the text receive bubble and put it there too?"),

        "config_shared_tools"    to ("共有工具" to "Shared Tools"),
        "config_shared_hint"     to ("以下按钮会同时出现在笔记和文档工具栏中，长按可拖动排序。" to "These tools appear in both toolbars; long-press to reorder."),
        "config_optional_tools"  to ("可选工具" to "Optional Tools"),
        "config_optional_hint"   to ("点击图标变浅表示不显示，再点恢复；长按可拖动排序。AI中继默认不显示，打开后出现在笔记、文档和 Mosaic 中；链接文档只出现在笔记工具栏中。"
                                    to "Tap to fade a tool so it stays hidden; tap again to show it. Long-press to reorder. AI Relay is hidden by default; once shown it appears in notes, documents and Mosaic. Link Document appears only in the note toolbar."),
        "config_ai_ban_title"    to ("永久停用 AI" to "Turn off AI for good"),
        "config_ai_ban_desc"     to ("停用后 AI中继、Lexi 的「问 AI」和翻译都不能用，这里也不再列出 AI中继。只有卸载并重新安装 Notipal 才能恢复。"
                                    to "AI Relay, Lexi's \"Ask AI\" and translation stop working, and AI Relay is no longer listed here. Only uninstalling and reinstalling Notipal brings them back."),
        "config_ai_ban_button"   to ("停用" to "Turn off"),
        "config_ai_ban_confirm"  to ("确定永久停用 AI？AI中继、Lexi 的「问 AI」和翻译都将不能用，只有卸载并重新安装 Notipal 才能恢复。"
                                    to "Turn off AI for good? AI Relay, Lexi's \"Ask AI\" and translation will stop working. Only uninstalling and reinstalling Notipal brings them back."),
        "config_ai_banned"       to ("AI 已永久停用。卸载并重新安装 Notipal 后恢复。" to "AI is turned off for good. Uninstall and reinstall Notipal to bring it back."),
        "ai_off_tip"             to ("AI中继没有打开，可在 Notipal 设置的「可选工具」里打开" to "AI Relay is off. Turn it on under Optional Tools in Notipal settings."),
        "ai_banned_tip"          to ("AI 已在 Notipal 设置里永久停用" to "AI is turned off for good in Notipal settings"),
        "config_restore_defaults" to ("恢复默认" to "Restore Defaults"),
        "config_tool_image_capture" to ("插入图片 / 文档截图" to "Insert Image / Doc Screenshot"),
        "config_tool_clip_manager" to ("剪贴板管理" to "Clipboard Manager"),
        "config_tool_text"       to ("文本接收" to "Text Receive"),
        "config_tool_smart_lasso" to ("智能套索" to "Smart Lasso"),
        "capture_current_page_retry" to ("请在当前页重新圈选后发送" to "Select the current page region again to send"),
        "region_capture_busy" to ("正在截取…" to "Capturing…"),
        "smart_lasso_hint" to ("等待加载后" to "Wait for loading to finish"),
        "feature_not_ready" to ("这个功能在当前版本里还不能用" to "This feature is not available in this build yet"),
        "pen_selection_hint" to ("接下来会使用套索选中圈画区域的字迹" to "Next, the lasso will select the handwriting inside the area you circle"),
        "config_tool_link"       to ("链接文档" to "Insert Link"),
        "config_tool_ai_relay"   to ("AI中继" to "AI Relay"),
        "config_tool_ink_palette" to ("笔迹调色板" to "Ink Palette"),
        "config_tool_pen_slots"  to ("笔槽" to "Pen Slots"),
        "config_tool_collapse"   to ("收纳工具栏" to "Collapse Toolbar"),

        "palette_thickness"      to ("粗细" to "Thickness"),
        "palette_pen_type"       to ("笔型" to "Pen Type"),
        "palette_apply"          to ("应用" to "Apply"),
        "palette_delete_confirm" to ("确定重置 %d 个未锁定笔槽？已锁定的笔槽将保留。" to "Reset %d unlocked pen slots? Locked slots will be kept."),
        "palette_lock_slot"      to ("锁定" to "Lock"),
        "palette_unlock_slot"    to ("解锁" to "Unlock"),
        "palette_slot_locked"    to ("笔槽已锁定" to "Pen slot locked"),
        "palette_select_slot_to_lock" to ("先选择要锁定的笔槽" to "Select a pen slot to lock"),
        "palette_reset"          to ("重置" to "Reset"),
        "palette_marker_light_gray" to ("浅灰马克笔" to "Light gray marker"),
        "palette_marker_dark_gray" to ("深灰马克笔" to "Dark gray marker"),
        "palette_mosaic_retry" to ("请重新选择 Mosaic 字迹后应用" to "Select Mosaic strokes again and apply"),
        "palette_header_title"   to ("笔槽设置" to "Pen Slot Settings"),
        "palette_open_settings"  to ("设置" to "Settings"),
        "palette_bubble_hint"    to ("先圈选笔迹，再点下方笔槽一键换笔" to "Lasso strokes, then tap a slot to restyle them"),
        "palette_bubble_empty"   to ("还没有笔槽：点工具栏的「笔迹调色板」添加" to "No slots yet: tap Ink Palette on the toolbar to add"),
        "palette_use"            to ("使用" to "Use"),
        "palette_slot_title"     to ("笔槽 %d · %s" to "Slot %d · %s"),
        "palette_fold"           to ("收起" to "Fold"),
        "palette_unfold"         to ("展开" to "Expand"),
        "palette_color"          to ("颜色" to "Color"),
        "palette_doc_pick_pen"   to ("文档正在选字或高亮，请先点侧栏的笔，再换笔槽" to "The document is in text selection or highlight mode. Tap the pen in the sidebar first, then pick a slot."),
        "palette_host_failed"    to ("没能换笔，请再试一次" to "Couldn't switch the pen. Try again."),
        "palette_host_unknown"   to ("不知道宿主原来用的工具，请在侧栏点一下" to "Notipal doesn't know which tool the host was using. Tap it in the sidebar."),
        "color_black"            to ("黑色" to "Black"),
        "color_dark_gray"        to ("深灰" to "Dark gray"),
        "color_light_gray"       to ("浅灰" to "Light gray"),
        "color_white"            to ("白色" to "White"),

        "pen_needle"             to ("针管笔" to "Needle"),
        "pen_pencil"             to ("铅笔" to "Pencil"),
        "pen_calligraphy"        to ("书法笔" to "Brush"),
        "pen_marker"             to ("马克笔" to "Marker"),
        "pen_ink"                to ("墨水笔" to "Ink Pen"),
        "pen_eraser"             to ("橡皮" to "Eraser"),
        "pen_lasso"              to ("套索" to "Lasso"),
        "filter"                 to ("滤镜" to "Filter"),
        "filter_original"        to ("原图" to "Original"),
        "filter_enhance"         to ("文档增强" to "Enhance"),
        "filter_text_bw"         to ("黑白文本" to "B&W Text"),
        "density"                to ("浓度" to "Density"),

        "perm_required"          to ("需要权限" to "Permission Required"),
        "perm_desc_internet"     to ("Notipal 需要访问局域网以提供 LocalSend 发送与接收"
                                     to "Notipal needs LAN access for LocalSend send and receive"),
        "perm_desc_file_write"   to ("Notipal 需要写入存储以保存剪藏与配置"
                                     to "Notipal needs storage write access to save clips and settings"),
        "perm_desc_file_delete"  to ("Notipal 需要删除存储中的临时导出文件"
                                     to "Notipal needs storage delete access for temporary export files"),
        "perm_desc_file_read"    to ("Notipal 需要读取笔记与文档以提供快捷工具"
                                     to "Notipal needs read access to notes and documents for the toolbar"),

        "relay_delete"           to ("删除" to "Delete"),
        "relay_clear"            to ("清除" to "Clear"),
        "relay_insert"           to ("插入" to "Insert"),
        "relay_copy"             to ("复制" to "Copy"),
        "relay_copied"           to ("已复制到剪贴板" to "Copied to the clipboard"),
        "relay_selected_rows"    to ("%d 行" to "%d rows"),
        "relay_empty"            to ("暂无 AI 对话" to "No AI Chats Yet"),
        "relay_empty_desc"       to ("在笔记里用 AIRelay 提问后，对话会显示在这里" to "Ask through AIRelay in a note and the chat will appear here."),
        "relay_sent_to_note"     to ("已写入笔记" to "Sent to note"),
        "relay_source_ai"        to ("AI" to "AI"),
        "relay_source_manual"    to ("手动" to "Manual"),
        "relay_source_dictation" to ("听写" to "Dictation"),
        "relay_tab_starred"      to ("收藏" to "Starred"),
        "relay_star"             to ("收藏" to "Star"),
        "relay_unstar"           to ("取消收藏" to "Unstar"),
        "relay_starred_empty"    to ("暂无收藏" to "No Favorites Yet"),
        "relay_starred_hint"     to ("选中对话或录音后点星标，或在回复顶栏点星标，收藏的内容会显示在这里" to "Pick chats or recordings and tap the star, or tap the star on a reply; they will appear here."),
                                    
        "relay_nav_chat"         to ("AI 对话" to "AI chats"),
        "relay_nav_audio"        to ("录音" to "Recordings"),
        "relay_nav_settings"     to ("设置" to "Settings"),
        "relay_settings_connection" to ("连接" to "Connection"),
        "relay_settings_window"  to ("窗口" to "Window"),
                                                   
        "relay_audio_empty"      to ("还没有录音" to "No Recordings Yet"),
        "relay_audio_empty_desc" to ("点上面的开始录音，用手机麦克风录音并转成文字；在手机 RikkaHub 上录的也会显示在这里" to "Tap Record above to record with the phone's microphone and transcribe it. Recordings made in RikkaHub on the phone show up here too."),
        "relay_audio_start"      to ("开始录音" to "Record"),
        "relay_audio_stop"       to ("停止" to "Stop"),
        "relay_audio_idle"       to ("手机麦克风待命" to "Phone microphone ready"),
        "relay_audio_starting"   to ("手机正在开始录音…" to "The phone is starting to record…"),
        "relay_audio_recording"  to ("正在录音 · %s · %d 字" to "Recording · %s · %d chars"),
        "relay_audio_processing" to ("正在识别最后一段…" to "Recognizing the last part…"),
        "relay_audio_last_error" to ("上次没录成：%s" to "Last recording failed: %s"),
        "relay_audio_connecting" to ("正在连接手机…" to "Connecting to the phone…"),
        "relay_audio_offline"    to ("手机未连接，下面是上次的列表" to "Phone not connected; this is the last list"),
        "relay_audio_no_phone"   to ("还没有配对手机上的 RikkaHub" to "No RikkaHub phone paired yet"),
        "relay_audio_web"        to ("网页模式没有语音转录，要用请在设置里改回 RikkaHub" to "The web backend has no transcripts; switch back to RikkaHub in the settings"),
        "relay_audio_unsupported" to ("手机上的 RikkaHub 没有语音转录功能，请更新" to "This RikkaHub has no transcripts; please update it"),
        "relay_audio_chars"      to ("%d 字" to "%d chars"),
        "relay_audio_analyses"   to ("%d 条分析" to "%d analyses"),
        "relay_audio_from_notipal" to ("从 Supernote 开始" to "Started on Supernote"),
        "relay_audio_live"       to ("正在录音…" to "Recording…"),
        "relay_audio_live_processing" to ("识别中…" to "Recognizing…"),
        "relay_audio_analyzing"  to ("正在分析…" to "Analyzing…"),
        "relay_audio_back"       to ("全部录音" to "All recordings"),
        "relay_audio_analyze"    to ("AI 分析" to "AI analysis"),
        "relay_audio_ask"        to ("提问" to "Ask"),
        "relay_audio_conversation" to ("转为对话" to "Open as chat"),
        "relay_audio_stop_recording" to ("停止录音" to "Stop recording"),
        "relay_audio_pick_prompt" to ("用哪个提示词：" to "Prompt:"),
        "relay_audio_no_prompts" to ("手机上没有提示词，请在 RikkaHub 的语音转录页添加" to "No prompts on the phone; add some on RikkaHub's transcription page"),
        "relay_audio_loading"    to ("正在加载全文…" to "Loading…"),
        "relay_audio_waiting_text" to ("等待第一段识别结果（每 15 秒识别一段）" to "Waiting for the first part (recognized every 15 s)"),
        "relay_audio_no_text"    to ("这次没有识别出文字" to "Nothing was recognized"),
        "relay_audio_error"      to ("出错：%s" to "Error: %s"),
        "relay_audio_analysis_failed" to ("分析失败：%s" to "Analysis failed: %s"),
        "relay_audio_inserted"   to ("已发送到笔记" to "Sent to the note"),
        "relay_audio_doc_mode"   to ("文档里不能插入，请在笔记里使用" to "Can't insert into a document; use it in a note"),
        "relay_kind_transcript"  to ("语音转录" to "Transcript"),
        "relay_transcript_card"  to ("语音转录：%s" to "Voice transcript: %s"),
                    
        "relay_voice"            to ("语音" to "Voice"),
                       
        "relay_tool_lasso"       to ("圈选提问" to "Handwriting Lasso"),
        "relay_tool_image"       to ("框选提问" to "Region Capture"),
        "relay_tool_mode"        to ("文字 / 公式" to "Text / formula"),
        "ai_mode_text"           to ("圈选提问：识别成文字" to "Ask about lasso: recognised as text"),
        "ai_mode_formula"        to ("圈选提问：发图给 AI 读公式" to "Ask about lasso: image for the AI to read formulas"),
        "config_sec_textbox"     to ("插入的文本框" to "Inserted text boxes"),
        "config_textbox_size"    to ("字号" to "Font size"),
        "config_textbox_font"    to ("字体" to "Font"),
        "config_textbox_change"  to ("更换" to "Change"),
        "config_textbox_font_default" to ("默认字体" to "Default font"),
        "config_textbox_font_none" to ("%s 里没有字体文件（.ttf / .otf）" to "No font files (.ttf / .otf) in %s"),
        "config_sec_formula_dev" to ("公式（开发包）" to "Formulas (dev build)"),
        "config_formula_selftest" to ("公式笔画自测" to "Formula stroke self-test"),
        "config_formula_selftest_hint" to ("在一页笔记上运行，结果写进日志" to "Run on a note page; results go to the log"),
        "config_formula_selftest_run" to ("运行" to "Run"),
                                            
        "relay_tool_pages_doc"   to ("附加文档" to "Attach document"),
        "relay_tool_pages_note"  to ("附加笔记" to "Attach note"),
        "relay_pages_pick_title" to ("选择发给 AI 的页面" to "Choose pages to send to the AI"),
        "relay_pages_making"     to ("正在把选中的页面转成 PDF" to "Turning the chosen pages into a PDF"),
        "relay_pages_progress"   to ("正在把选中的页面转成 PDF：第 %d/%d 页" to "Turning the chosen pages into a PDF: page %d of %d"),
                                      
        "relay_pages_reading"    to ("正在读取选中的页面" to "Reading the chosen pages"),
        "relay_pages_reading_progress" to ("正在读取选中的页面：第 %d/%d 页" to "Reading the chosen pages: page %d of %d"),
        "relay_pages_chip"       to ("%d 页" to "%d pages"),
        "relay_pages_no_file"    to ("无法读取当前的文档或笔记" to "Could not read the current document or note"),
        "relay_pages_not_pdf"    to ("当前文档不是 PDF，只能附加 PDF 文档的页面" to "This document is not a PDF; only pages of a PDF can be attached"),
        "relay_pages_failed"     to ("选中的页面没能转成 PDF" to "The chosen pages could not be turned into a PDF"),
        "relay_pages_too_large"  to ("选中的页面转成 PDF 后超过 14 MB，请少选几页" to "The chosen pages make a PDF over 14 MB; choose fewer pages"),
        "relay_pages_plain"      to ("批注没能带上，已附加不含批注的页面" to "The annotations could not be included; the pages are attached without them"),
        "relay_pages_plain_outdated" to ("当前 DocuCraft 版本不支持导出批注，已附加不含批注的页面，更新后可带批注"
            to "This DocuCraft version cannot export annotations; the pages are attached without them. Update it to include them."),
        "relay_voice_chip_recording" to ("录音中 · %d 字" to "Recording · %d chars"),
        "relay_voice_chip_processing" to ("识别中…" to "Recognizing…"),
        "relay_voice_chip"       to ("%d 字" to "%d chars"),
        "relay_voice_started"    to ("手机开始录音，再点麦克风停止" to "Recording on the phone; tap the mic again to stop"),
        "relay_voice_wait"       to ("录音还没识别完，识别完再发送" to "The recording is still being recognized; send once it is done"),
        "relay_voice_label"      to ("语音" to "Voice"),
        "relay_voice_inline"     to ("语音：" to "Voice: "),
        "relay_doc_alt"          to ("[附件: %s]" to "[Attachment: %s]"),
        "relay_voice_web"        to ("网页模式没有语音转录" to "The web backend has no transcripts"),
        "relay_voice_unpaired"   to ("还没有配对手机上的 RikkaHub" to "No RikkaHub phone paired yet"),
        "relay_voice_unreachable" to ("没有连上手机上的 RikkaHub" to "Could not reach RikkaHub on the phone"),
        "relay_search_hint"      to ("搜索对话内容" to "Search conversations"),
        "relay_search_go"        to ("搜索" to "Search"),
        "relay_search_none"      to ("没有找到「%s」" to "Nothing Found for \u201c%s\u201d"),
        "relay_search_none_desc" to ("搜索会查找问题和回复的全文，换个关键词试试" to "Search looks through questions and replies. Try other words."),
        "relay_row_replies"      to ("AI 对话 · %d 条回复" to "AI chat · %d replies"),
        "relay_picked"           to ("已选 %d 项" to "%d selected"),
        "relay_day_today"        to ("今天" to "Today"),
        "relay_day_yesterday"    to ("昨天" to "Yesterday"),
        "relay_day_week"         to ("本周" to "This week"),
        "relay_day_earlier"      to ("更早" to "Earlier"),
        "picker_first_page"      to ("第一页" to "First page"),
        "picker_previous_page"   to ("上一页" to "Previous page"),
        "picker_next_page"       to ("下一页" to "Next page"),
        "picker_last_page"       to ("最后一页" to "Last page"),
        "relay_msg_unavailable"  to ("消息不可用" to "Message unavailable"),
        "relay_no_message"       to ("没有消息" to "No message"),
        "relay_select"           to ("选择" to "Select"),
        "relay_image_alt"        to ("[图片: %s]" to "[Image: %s]"),
        "relay_image_close"      to ("点一下关闭" to "Tap to close"),
        "relay_image_part"       to ("[图片]" to "[Image]"),
        "relay_chat_hint"        to ("接着问…" to "Ask a follow-up…"),
        "relay_chat_stop"        to ("停止" to "Stop"),
        "relay_chat_you"         to ("我" to "Me"),
        "relay_chat_generating"  to ("正在回复…" to "Replying…"),
        "relay_chat_failed"      to ("没发出去，确认手机已连接后重试" to "Not sent. Check the phone connection and retry."),
        "relay_new_chat"         to ("新对话" to "New chat"),
        "relay_tab_new"          to ("新" to "New"),
        "relay_tab_full"         to ("全屏" to "Full"),
        "relay_tab_mini"         to ("小窗" to "Window"),
        "relay_new_chat_hint"    to ("输入问题，开始新对话" to "Ask something to start a new chat"),
        "relay_current_chat_hint" to ("输入问题，接在当前对话后面" to "Ask something in the current chat"),
        "relay_recent"           to ("最近" to "Recent"),
        "relay_inbox_link"       to ("收件箱" to "Inbox"),
        "relay_compose_hint"     to ("用套索圈选后点选区提问，或点图像提问框选区域，也可以直接在下面输入问题" to "Lasso something and tap Ask about selection, tap Ask about image to frame an area, or type a question below"),
        "relay_waiting"          to ("等待 AI 回复" to "Waiting for AI"),
        "relay_reply_arrived"    to ("新回复到了，在最近列表里" to "New reply · see Recent"),
        "relay_not_connected"    to ("没有连上手机，没有发送" to "Phone not connected · nothing sent"),
        "relay_unpaired"         to ("还没有配对手机，没有发送" to "No phone paired · nothing sent"),
        "relay_reply_timeout"    to ("AI 无响应，请检查中转站" to "AI timed out · check the relay"),
        "relay_insert_note"      to ("插入笔记" to "Insert"),
        "relay_inserting"        to ("正在插入笔记…" to "Inserting into note…"),
        "relay_lexi_sent"        to ("已将消息内容发送给局域网设备内的 AI 客户端。AIRelay 没有开启，回复请在该设备上查看。" to "Sent to the AI client on a device in your local network. AIRelay is off, so read the reply on that device."),
        "relay_lexi_sent_web"    to ("已将消息内容发送给网页。AIRelay 没有开启，回复请在网页上查看。" to "Sent to the web page. AIRelay is off, so read the reply on the page."),
        "relay_lexi_no_page"     to ("网页未连接，消息没有发出。请在手机或电脑的浏览器里打开网页，填好 API Key。" to "No web page is connected, so nothing was sent. Open the page in a phone or computer browser and fill in an API key."),
        "relay_lexi_unpaired"    to ("还没有配对局域网设备内的 AI 客户端，消息没有发出。请先点工具栏的 AI中继 并完成配对。" to "No AI client on your local network is paired yet, so nothing was sent. Tap AI Relay on the toolbar and pair first."),
        "relay_lexi_unreachable" to ("没有连上局域网设备内的 AI 客户端，消息没有发出。请确认该设备上的 RikkaHub 已打开，并和 Supernote 在同一局域网。" to "Could not reach the AI client on your local network, so nothing was sent. Check that RikkaHub is open on that device and on the same network as the Supernote."),
        "relay_lexi_refused"     to ("局域网设备内的 AI 客户端没有接收这条消息。" to "The AI client on your local network did not accept the message."),

        "stitch_mode_strip"      to ("长图" to "Long"),
        "stitch_mode_grid"       to ("拼图" to "Grid"),
        "stitch_add_page"        to ("继续截图" to "Add Page"),
        "stitch_auto_align"      to ("自动对齐" to "Auto Align"),
        "stitch_reverse"         to ("倒序" to "Reverse"),
        "stitch_remove_last"     to ("删除末张" to "Remove Last"),
        "stitch_next"            to ("下一步" to "Next"),
        "stitch_seam"            to ("接缝 %d" to "Seam %d"),
        "stitch_overlap"         to ("重叠 %d px" to "Overlap %d px"),
        "stitch_aligning"        to ("正在对齐…" to "Aligning…"),
        "stitch_cols"            to ("列数" to "Columns"),
        "stitch_order_row"       to ("按行" to "By Row"),
        "stitch_order_col"       to ("按列" to "By Column"),
    )

                                              
    fun get(key: String, vararg args: Any): String {
        val template = variant?.let { MORE[it]?.get(key) } ?: run {
            val pair = STRINGS[key] ?: return key
            if (isZh) pair.first else pair.second
        }
        return if (args.isEmpty()) template else String.format(template, *args)
    }

    fun itemCount(count: Int): String = if (isZh) "共${count}项" else "$count items"
}
