// ui/results/ReportDetails.kt
package com.quantum_prof.vtscansuite.ui.results

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quantum_prof.vtscansuite.R
import com.quantum_prof.vtscansuite.data.model.AndroguardInfo
import com.quantum_prof.vtscansuite.data.model.ReportAttributes
import com.quantum_prof.vtscansuite.data.model.SandboxVerdict
import com.quantum_prof.vtscansuite.data.model.YaraResult
import com.quantum_prof.vtscansuite.ui.components.CopyableField
import com.quantum_prof.vtscansuite.ui.components.ExpandableCard
import com.quantum_prof.vtscansuite.ui.components.HashPattern
import com.quantum_prof.vtscansuite.ui.components.HelpIcon
import com.quantum_prof.vtscansuite.ui.components.KeyValueRow
import com.quantum_prof.vtscansuite.ui.components.LocalShowHelp
import com.quantum_prof.vtscansuite.ui.components.NumberTiles
import com.quantum_prof.vtscansuite.ui.components.RankTrack
import com.quantum_prof.vtscansuite.ui.components.Route
import com.quantum_prof.vtscansuite.ui.components.Share
import com.quantum_prof.vtscansuite.ui.components.ShareBars
import com.quantum_prof.vtscansuite.ui.components.Stop
import com.quantum_prof.vtscansuite.ui.components.TagFlow
import com.quantum_prof.vtscansuite.ui.components.VersionStrip
import com.quantum_prof.vtscansuite.ui.components.androidVersion
import com.quantum_prof.vtscansuite.ui.theme.expressive
import com.quantum_prof.vtscansuite.ui.util.HapticType
import com.quantum_prof.vtscansuite.ui.util.asDisplayString
import com.quantum_prof.vtscansuite.ui.util.formatDay
import com.quantum_prof.vtscansuite.ui.util.formatFileSize
import com.quantum_prof.vtscansuite.ui.util.triggerHaptic
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** Laienverständliche Erklärungen je Abschnitt – erklären auch die einzelnen Unterpunkte. */
internal object Help {
    const val THREAT = "What the engines believe this is. Every engine uses its own names, so VirusTotal counts which ones come up most.\n" +
        "• The number in brackets is how many engines used that name."
    const val FILE_IDENTITY = "The file or app this report is about.\n" +
        "• The kind is detected from the content, not from the name. A document that turns out to be a program is a warning sign."
    const val FILE_DETAILS = "How VirusTotal recognized the file.\n" +
        "• Magic — the format according to its first bytes.\n" +
        "• TrID — how likely each file type is, judging by the content.\n" +
        "• Other names — names under which people submitted the same file."
    const val URL = "The link this report is about.\n" +
        "• Leads to — where you end up after all redirects.\n" +
        "• Website — the domain the link belongs to. Very new domains are a common sign of phishing."
    const val LINK_DETAILS = "What the server answered when VirusTotal opened the link.\n" +
        "• HTTP status — 200 means the page was delivered, 404 that it doesn't exist.\n" +
        "• Topics — labels that vendors assign to the site.\n" +
        "• Threat names — threats associated with the link, if any.\n" +
        "• Trackers — services that follow visitors, found on this page over time."
    const val DOMAIN = "What VirusTotal knows about the website the link belongs to, independent of this one page.\n" +
        "• Registered — very new domains are a common sign of phishing.\n" +
        "• Certificate — proves that the connection is encrypted, not that the site is honest.\n" +
        "• Popularity — its rank in public top-site lists, if it is listed at all.\n" +
        "• Topics — labels that vendors assign to the site."
    const val COMMENTS = "Notes other VirusTotal users left about this item, newest first. They often explain what a file really does or warn about a scam.\n" +
        "• Anyone with an account can write one, and nobody checks them. Treat them as hints, not facts.\n" +
        "• ▲ / ▼ — how other users rated the comment.\n" +
        "• Loading them is a separate request and counts against your daily quota."
    const val HASHES = "Cryptographic fingerprints of the file — unique IDs you can use to look it up elsewhere or to prove two files are identical. Tap any value to copy it.\n" +
        "• SHA-256 / SHA-1 / MD5 — standard content hashes (SHA-256 is the strongest).\n" +
        "• SSDEEP / TLSH — \"fuzzy\" hashes that also match near-identical files.\n" +
        "• VHASH / Authentihash / Permhash — VirusTotal and signature/permission-based fingerprints."
    const val HISTORY = "How long VirusTotal has known this, and what its users think.\n" +
        "• Brand-new and unknown is not bad by itself, but there has been little time to find something.\n" +
        "• Community votes and score come from users, not from engines. A negative score is a bad sign."
    const val ANDROID = "Static analysis of the Android app via Androguard (without running it).\n" +
        "• Package / Main activity — the app's ID and entry screen.\n" +
        "• Version code — the app's internal build number.\n" +
        "• Min / Target SDK — the Android versions it supports and targets."
    const val PERMISSIONS = "Android permissions the app requests. Highlighted entries are sensitive — they can access SMS, calls, contacts, location, camera, microphone or storage. Many dangerous permissions on an unknown app is a red flag."
    const val SANDBOX = "Verdicts from automated sandboxes that actually ran the file in an isolated environment to watch its behaviour.\n" +
        "• Sandbox name — which analysis system produced the verdict.\n" +
        "• Category — its overall judgement (e.g. malicious).\n" +
        "• Malware names / classification — threats the sandbox observed at runtime."
    const val YARA = "Community-contributed YARA rules that matched this file. Each rule is a pattern describing known malware or noteworthy traits.\n" +
        "• Rule name & description — what the rule looks for.\n" +
        "• Ruleset & author — where the rule comes from."
    const val SIGNATURE = "Digital code-signing details: who signed the file and whether the signature is valid. A trusted, valid signature makes tampering less likely."
    const val PE = "Internal structure of a Windows executable (PE format): its sections, imported libraries and header fields. Unusual imports or packed sections can hint at malicious behaviour."
    const val EXIF = "Metadata embedded in the file by the tool that created it — for example author, software, camera model and timestamps."
    const val ADDITIONAL = "Every other field VirusTotal returned for this item that doesn't have a dedicated section above — shown exactly as the API delivered it, so nothing is hidden (e.g. packers, Sigma/IDS results, format-specific metadata, capabilities…)."
}


/**
 * Top-Level-`attributes`-Schlüssel, die bereits eine eigene Karte oben haben. Alles andere
 * aus der Roh-JSON landet im Detailed-Modus in „Additional data" – so fehlt garantiert nichts.
 */
internal val HANDLED_ATTR_KEYS = setOf(
    "last_analysis_stats", "last_analysis_results",
    "meaningful_name", "names", "size", "magic",
    "type_description", "type_extension", "type_tags", "tags", "trid",
    "md5", "sha1", "sha256", "ssdeep", "tlsh", "vhash", "authentihash", "permhash",
    "reputation", "total_votes",
    "first_submission_date", "last_submission_date", "last_analysis_date", "creation_date",
    "times_submitted", "unique_sources",
    "popular_threat_classification",
    "sandbox_verdicts", "crowdsourced_yara_results",
    "androguard", "signature_info", "pe_info", "exiftool",
    "url", "last_final_url", "title", "categories",
    "last_http_response_code", "last_http_response_content_length",
    "redirection_chain", "outgoing_links", "threat_names",
    "has_content", "last_http_response_content_sha256", "targeted_brand", "trackers", "html_meta",
    "last_http_response_headers", "last_http_response_cookies", "last_modification_date"
)

// Die Technik eines Berichts in wenigen Gruppen, alle zugeklappt. Hier behalten die Fachbegriffe
// ihren Platz: Wer sie sucht, soll sie wiederfinden.

/** Alles über die Datei, was nicht schon unter „What was checked“ steht. */
@Composable
internal fun FileGroup(attr: ReportAttributes) = ExpandableCard(
    title = stringResource(R.string.report_group_file), icon = Icons.Default.Description, help = Help.FILE_DETAILS
) {
    attr.meaningfulName?.let { KeyValueRow(stringResource(R.string.report_vt_name), it) }
    attr.typeExtension?.let { KeyValueRow("Extension", ".$it") }
    RecordUpdatedRow(attr)
    attr.magic?.let { KeyValueRow(stringResource(R.string.report_magic), it) }
    if (attr.trid.isNotEmpty()) {
        FieldLabel(stringResource(R.string.report_trid))
        ShareBars(attr.trid.take(5).map { Share(it.fileType, "${it.probability}%", (it.probability / 100).toFloat()) })
    }
    if (attr.typeTags.isNotEmpty() || attr.tags.isNotEmpty()) {
        FieldLabel("Tags")
        TagFlow((attr.typeTags + attr.tags).distinct())
    }
    if (attr.names.size > 1) Fold(stringResource(R.string.report_other_names), attr.names.size) {
        attr.names.take(8).forEach { BulletLine(it) }
        if (attr.names.size > 8) Quiet("+${attr.names.size - 8}")
    }
    attr.exiftool?.let { Fold(stringResource(R.string.report_exif), help = Help.EXIF) { JsonDetailList(it) } }
    attr.peInfo?.let { Fold(stringResource(R.string.report_pe), help = Help.PE) { JsonDetailList(it) } }
}

@Composable
internal fun LinkGroup(attr: ReportAttributes) = ExpandableCard(
    title = stringResource(R.string.report_group_link), icon = Icons.Default.Link, help = Help.LINK_DETAILS
) {
    descriptionOf(attr.htmlMeta)?.let {
        FieldLabel(stringResource(R.string.report_page_description))
        Text(it, style = MaterialTheme.typography.bodyMedium)
    }
    attr.lastHttpResponseCode?.let { KeyValueRow(stringResource(R.string.report_http_status), "$it") }
    attr.lastHttpResponseContentLength?.let { KeyValueRow(stringResource(R.string.report_page_size), formatFileSize(it)) }
    if (attr.hasContent == false) KeyValueRow(stringResource(R.string.report_page_content), stringResource(R.string.report_page_empty))
    RecordUpdatedRow(attr)
    val categories = remember(attr.categories) { attr.categories.values.distinct() }
    if (categories.isNotEmpty()) {
        FieldLabel(stringResource(R.string.report_topics))
        TagFlow(categories)
    }
    if (attr.threatNames.isNotEmpty()) {
        FieldLabel("Threat names")
        TagFlow(attr.threatNames)
    }
    if (attr.tags.isNotEmpty()) {
        FieldLabel("Tags")
        TagFlow(attr.tags)
    }
    if (attr.redirectionChain.isNotEmpty()) {
        FieldLabel(stringResource(R.string.report_redirects))
        val way = remember(attr) { (listOfNotNull(attr.url) + attr.redirectionChain + listOfNotNull(attr.finalUrl)).distinct() }
        Route(way.map { Stop(it.substringAfter("://").substringBefore('/'), it) })
    }
    if (attr.outgoingLinks.isNotEmpty()) Fold(stringResource(R.string.report_outgoing), attr.outgoingLinks.size) {
        attr.outgoingLinks.take(40).forEach { BulletLine(it) }
        if (attr.outgoingLinks.size > 40) Quiet("+${attr.outgoingLinks.size - 40}")
    }
    val trackers = remember(attr.trackers) { trackersOf(attr.trackers) }
    if (trackers.isNotEmpty()) Fold(stringResource(R.string.report_trackers), trackers.size) {
        trackers.forEach { TrackerItem(it) }
    }
    JsonFold(stringResource(R.string.report_html_meta), attr.htmlMeta)
    JsonFold(stringResource(R.string.report_http_headers), attr.lastHttpResponseHeaders)
    JsonFold(stringResource(R.string.report_http_cookies), attr.lastHttpResponseCookies)
    attr.lastHttpResponseContentSha256?.let { CopyableField(stringResource(R.string.report_page_hash), it) }
}

@Composable
private fun TrackerItem(tracker: Tracker) = Item {
    Text(tracker.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    if (tracker.ids.isNotEmpty()) Text(tracker.ids.joinToString(", "), style = MaterialTheme.typography.bodySmall)
    formatDay(tracker.lastSeen)?.let { Quiet(stringResource(R.string.report_tracker_seen, it)) }
    tracker.scripts.take(5).forEach { BulletLine(it) }
    if (tracker.scripts.size > 5) Quiet("+${tracker.scripts.size - 5}")
}

@Composable
private fun JsonFold(title: String, json: JsonElement?) {
    val fields = json as? JsonObject ?: return
    if (fields.isNotEmpty()) Fold(title, fields.size) { JsonDetailList(fields) }
}

/** Gilt dem Eintrag bei VirusTotal, nicht der Datei oder Seite, und steht deshalb nicht im Verlauf. */
@Composable
private fun RecordUpdatedRow(attr: ReportAttributes) {
    formatDay(attr.lastModificationDate)?.let { KeyValueRow(stringResource(R.string.report_record_updated), it) }
}

@Composable
internal fun WebsiteGroup(info: DomainInfo.Ready) = ExpandableCard(
    title = stringResource(R.string.report_group_website), icon = Icons.Default.Public, help = Help.DOMAIN
) {
    val a = info.attributes
    KeyValueRow("Domain", info.domain)
    WebsiteVotesRow(a)
    RegisteredRow(a)
    a.registrar?.let { KeyValueRow("Registrar", it) }
    formatDay(a.firstSeenDate)?.let { KeyValueRow(stringResource(R.string.report_first_seen), it) }
    remember(a.lastHttpsCertificate) { certificateOf(a.lastHttpsCertificate) }?.let { certificate ->
        certificate.issuer?.let { KeyValueRow(stringResource(R.string.report_certificate_issuer), it) }
        listOfNotNull(formatDay(certificate.from), formatDay(certificate.until)).takeIf { it.isNotEmpty() }?.let {
            KeyValueRow(stringResource(R.string.report_certificate_valid), it.joinToString(" \u2013 "))
        }
    }
    a.reputation?.let { KeyValueRow(stringResource(R.string.report_reputation), "$it") }
    val best = remember(a.popularityRanks) {
        a.popularityRanks.mapNotNull { (list, r) -> r.rank?.let { list to it } }.minByOrNull { it.second }
    }
    KeyValueRow(
        stringResource(R.string.report_popularity),
        best?.let { (list, rank) -> "Top ${"%,d".format(rank)} ($list)" } ?: stringResource(R.string.report_unpopular)
    )
    best?.let { RankTrack(it.second) }
    a.totalVotes?.takeIf { it.harmless + it.malicious > 0 }?.let { CommunityVotes(it) }
    val categories = remember(a.categories) { a.categories.values.distinct() }
    if (categories.isNotEmpty()) {
        FieldLabel(stringResource(R.string.report_topics))
        TagFlow(categories)
    }
}

@Composable
internal fun AndroidGroup(ag: AndroguardInfo) = ExpandableCard(
    title = stringResource(R.string.report_group_android), icon = Icons.Default.Android, help = Help.ANDROID
) {
    ag.packageName?.let { KeyValueRow("Package", it) }
    ag.mainActivity?.let { KeyValueRow("Main activity", it) }
    ag.internalVersionCode.asDisplayString()?.let { KeyValueRow("Version code", it) }
    val min = ag.minSdkVersion.asDisplayString()
    val target = ag.targetSdkVersion.asDisplayString()
    min?.let { KeyValueRow(stringResource(R.string.report_min_sdk), sdkText(it)) }
    target?.let { KeyValueRow(stringResource(R.string.report_target_sdk), sdkText(it)) }
    min?.toIntOrNull()?.let { from -> target?.toIntOrNull()?.takeIf { it >= from }?.let { VersionStrip(from, it) } }
    // Was an private Daten kommt, steht oben.
    val permissions = remember(ag) { ag.permissions?.keys?.sortedWith(compareBy({ !isSensitive(it) }, { it })).orEmpty() }
    val sensitive = permissions.count(::isSensitive)
    NumberTiles(
        listOf(
            stringResource(R.string.report_permissions) to permissions.size,
            stringResource(R.string.report_permissions_sensitive) to sensitive,
            "Activities" to ag.activities.size, "Services" to ag.services.size,
            "Receivers" to ag.receivers.size, "Providers" to ag.providers.size
        ).map { (label, n) -> label to "$n" }
    )
    if (permissions.isNotEmpty()) Fold("Permissions", permissions.size, Help.PERMISSIONS) {
        permissions.forEach { PermissionRow(it) }
    }
    listOf(
        "Activities" to ag.activities, "Services" to ag.services, "Receivers" to ag.receivers,
        "Providers" to ag.providers, "Libraries" to ag.libraries
    ).forEach { (title, parts) ->
        if (parts.isNotEmpty()) Fold(title, parts.size) { parts.forEach { BulletLine(it) } }
    }
    ag.certificate?.let { Fold("Certificate") { JsonDetailList(it) } }
}

private val SENSITIVE = listOf("SMS", "CALL", "LOCATION", "CONTACTS", "CAMERA", "RECORD_AUDIO", "READ_PHONE", "STORAGE")

private fun isSensitive(permission: String) = SENSITIVE.any { permission.contains(it, ignoreCase = true) }

/** „30“ → „Android 11 (API 30)“ */
private fun sdkText(api: String): String =
    api.toIntOrNull()?.let(::androidVersion)?.let { "Android $it (API $api)" } ?: "API $api"

@Composable
private fun PermissionRow(perm: String) {
    val short = perm.substringAfterLast('.')
    val dangerous = isSensitive(perm)
    val accent = if (dangerous) MaterialTheme.expressive.danger else MaterialTheme.colorScheme.onSurfaceVariant
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Icon(
            if (dangerous) Icons.Default.Warning else Icons.Default.Lock,
            contentDescription = null, tint = accent, modifier = Modifier.size(16.dp)
        )
        Column {
            Text(short, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(perm, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Was beim Ausführen auffiel und welche bekannten Muster passen. */
@Composable
internal fun BehaviorGroup(attr: ReportAttributes) = ExpandableCard(
    title = stringResource(R.string.report_group_behavior), icon = Icons.Default.Science
) {
    if (attr.sandboxVerdicts.isNotEmpty()) {
        FieldLabel(stringResource(R.string.report_sandbox), Help.SANDBOX)
        attr.sandboxVerdicts.values.forEach { SandboxItem(it) }
    }
    if (attr.crowdsourcedYaraResults.isNotEmpty()) {
        FieldLabel(stringResource(R.string.report_yara), Help.YARA)
        attr.crowdsourcedYaraResults.forEach { YaraItem(it) }
    }
}

@Composable
private fun SandboxItem(v: SandboxVerdict) = Item {
    val isMalicious = v.category?.contains("malicious", true) == true
    Text(v.sandboxName ?: "Sandbox", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
    v.category?.let {
        Text(
            it,
            style = MaterialTheme.typography.bodySmall,
            color = if (isMalicious) MaterialTheme.expressive.danger else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    if (v.malwareNames.isNotEmpty()) {
        Text(v.malwareNames.joinToString(", "), style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
    }
    if (v.malwareClassification.isNotEmpty()) Quiet("Classification: ${v.malwareClassification.joinToString(", ")}")
}

@Composable
private fun YaraItem(yara: YaraResult) = Item {
    Text(
        yara.ruleName ?: "Rule",
        style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace
    )
    yara.description?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
    listOfNotNull(yara.rulesetName, yara.author?.let { "by $it" }).takeIf { it.isNotEmpty() }?.let { Quiet(it.joinToString(" · ")) }
}

@Composable
private fun Item(content: @Composable () -> Unit) = Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surfaceContainerHighest
) {
    Column(Modifier.padding(14.dp), Arrangement.spacedBy(4.dp)) { content() }
}

@Composable
internal fun FingerprintGroup(attr: ReportAttributes, id: String) = ExpandableCard(
    title = stringResource(R.string.report_group_fingerprints), icon = Icons.Default.Fingerprint, help = Help.HASHES
) {
    HashPattern(attr.sha256 ?: id)
    Quiet(stringResource(R.string.report_pattern))
    CopyableField("SHA-256", attr.sha256 ?: id)
    listOf(
        "SHA-1" to attr.sha1, "MD5" to attr.md5, "SSDEEP" to attr.ssdeep, "TLSH" to attr.tlsh, "VHASH" to attr.vhash,
        "Authentihash" to attr.authentihash, "Permhash" to attr.permhash
    ).forEach { (name, value) -> value?.let { CopyableField(name, it) } }
    attr.signatureInfo?.let { Fold(stringResource(R.string.report_signature), help = Help.SIGNATURE) { JsonDetailList(it) } }
}

/** Alles Übrige, was die API liefert, auch Felder, die das Modell nicht kennt. */
@Composable
internal fun ExtraGroup(extra: JsonObject) = ExpandableCard(
    title = stringResource(R.string.report_group_extra), icon = Icons.Default.DataObject,
    badge = "${extra.size}", help = Help.ADDITIONAL
) { JsonDetailList(extra) }

// ---- Bausteine ----

/** Ein aufklappbarer Abschnitt innerhalb einer Gruppe, ohne eigene Karte. */
@Composable
private fun Fold(title: String, count: Int? = null, help: String? = null, content: @Composable () -> Unit) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val view = LocalView.current
    val turn by animateFloatAsState(if (isOpen) 180f else 0f, label = "fold")
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.extraSmall)
                .clickable(role = Role.Button) {
                    triggerHaptic(view, HapticType.CLICK)
                    isOpen = !isOpen
                }
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            count?.let { Quiet("$it") }
            if (help != null && LocalShowHelp.current) HelpIcon(help)
            Icon(
                Icons.Default.KeyboardArrowDown,
                contentDescription = if (isOpen) "Collapse" else "Expand",
                modifier = Modifier.graphicsLayer { rotationZ = turn },
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        AnimatedVisibility(isOpen, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
            Column(Modifier.padding(bottom = 8.dp), Arrangement.spacedBy(8.dp)) { content() }
        }
    }
}

@Composable
internal fun FieldLabel(text: String, help: String? = null) = Row(verticalAlignment = Alignment.CenterVertically) {
    Text(
        text,
        Modifier.weight(1f),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    if (help != null && LocalShowHelp.current) HelpIcon(help)
}

@Composable
internal fun Quiet(text: String) =
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun BulletLine(text: String) = Text(
    "• $text", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace,
    maxLines = 2, overflow = TextOverflow.MiddleEllipsis
)

// ---- Felder, deren Aufbau erst der Bericht kennt ----

private const val JSON_MAX_DEPTH = 4
private const val JSON_MAX_KEYS = 100
private const val JSON_MAX_ARRAY = 30

@Composable
private fun JsonDetailList(obj: JsonObject, depth: Int = 0) {
    Column(
        modifier = Modifier.padding(start = (depth * 12).dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        obj.entries.take(JSON_MAX_KEYS).forEach { (key, value) ->
            JsonNode(prettifyKey(key), value, depth)
        }
        if (obj.size > JSON_MAX_KEYS) {
            KeyValueRow("", "+${obj.size - JSON_MAX_KEYS} more fields")
        }
    }
}

@Composable
private fun JsonNode(label: String, value: JsonElement, depth: Int) {
    when (value) {
        is JsonPrimitive -> KeyValueRow(label, value.content.ifBlank { "—" })
        is JsonArray -> {
            val primitives = value.mapNotNull { (it as? JsonPrimitive)?.content }
            when {
                value.isEmpty() -> KeyValueRow(label, "—")
                // Reines Werte-Array: kompakt in einer Zeile.
                primitives.size == value.size ->
                    KeyValueRow(label, primitives.take(12).joinToString(", ") + if (primitives.size > 12) " …" else "")
                depth < JSON_MAX_DEPTH -> {
                    JsonGroupLabel("$label (${value.size})")
                    Column(
                        modifier = Modifier.padding(start = ((depth + 1) * 12).dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        value.take(JSON_MAX_ARRAY).forEachIndexed { i, el ->
                            JsonNode("#${i + 1}", el, depth + 1)
                        }
                        if (value.size > JSON_MAX_ARRAY) KeyValueRow("", "+${value.size - JSON_MAX_ARRAY} more")
                    }
                }
                else -> KeyValueRow(label, "${value.size} entries")
            }
        }
        is JsonObject -> {
            if (value.isEmpty()) {
                KeyValueRow(label, "—")
            } else if (depth < JSON_MAX_DEPTH) {
                JsonGroupLabel(label)
                JsonDetailList(value, depth + 1)
            } else {
                KeyValueRow(label, "${value.size} fields")
            }
        }
    }
}

@Composable
private fun JsonGroupLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold
    )
}

private fun prettifyKey(key: String): String =
    key.replace('_', ' ').replaceFirstChar { it.uppercase() }
