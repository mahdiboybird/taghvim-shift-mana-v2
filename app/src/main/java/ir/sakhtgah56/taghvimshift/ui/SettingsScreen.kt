package ir.sakhtgah56.taghvimshift.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ir.sakhtgah56.taghvimshift.data.Backup
import ir.sakhtgah56.taghvimshift.data.Plan

@Composable
fun SettingsScreen(
    backup: Backup,
    plan: Plan,
    hasImported: Boolean,
    onSelectPlan: (Plan) -> Unit,
    onImport: () -> Unit,
    onReset: () -> Unit,
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { ScreenTitle("تنظیمات", "تیم، داده‌ها و دربارهٔ برنامه") }

        item { SectionTitle("تیم من") }
        item {
            SectionCard {
                TeamPicker(
                    plans = backup.plans,
                    current = plan,
                    backup = backup,
                    onSelect = onSelectPlan,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "چرخهٔ ${plan.cycleLength.toFa()} روزه · ${patternSummary(plan, backup)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item { SectionTitle("داده‌ها") }
        item {
            SectionCard {
                Text(
                    text = "فایل پشتیبان",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "همه‌چیز روی همین گوشی می‌ماند؛ برنامه به اینترنت نیاز ندارد.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = onImport, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("بارگذاری فایل پشتیبان (JSON)")
                }
                if (hasImported) {
                    TextButton(onClick = onReset, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "بازگشت به دادهٔ همراه برنامه",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }

        item { SectionTitle("درباره") }
        item {
            SectionCard {
                Text(
                    text = Credits.APP_NAME,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "تقویم شیفت کاری با تاریخ شمسی، مخصوص شرکت مانا",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = MaterialTheme.colorScheme.outlineVariant,
                )
                Text(
                    text = Credits.CREATOR,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
                Row(Modifier.fillMaxWidth()) {
                    TextButton(onClick = { openUrl(context, Credits.TELEGRAM_URL) }) {
                        Text(text = "تلگرام: ${Credits.TELEGRAM}", style = MaterialTheme.typography.labelMedium)
                    }
                }
                TextButton(onClick = { openUrl(context, Credits.WEB_URL) }) {
                    Text(text = "نسخهٔ وب: mana.mahdiboybird.workers.dev", style = MaterialTheme.typography.labelMedium)
                }
                Text(
                    text = "نسخه ${Credits.VERSION.toFaDigits()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item { CreditsFooter() }
    }
}