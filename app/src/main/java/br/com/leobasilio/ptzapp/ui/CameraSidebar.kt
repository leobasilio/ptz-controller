package br.com.leobasilio.ptzapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.leobasilio.ptzapp.R
import br.com.leobasilio.ptzapp.data.Camera
import br.com.leobasilio.ptzapp.ui.theme.AccentColor
import br.com.leobasilio.ptzapp.ui.theme.DividerColor
import br.com.leobasilio.ptzapp.ui.theme.SelectedItemBg
import br.com.leobasilio.ptzapp.ui.theme.SidebarBg
import br.com.leobasilio.ptzapp.ui.theme.TextPrimary
import br.com.leobasilio.ptzapp.ui.theme.TextSecondary

@Composable
fun CameraSidebar(
    cameras: List<Camera>,
    selectedCamera: Camera?,
    onSelectCamera: (Camera) -> Unit,
    onAddCamera: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.background(SidebarBg)) {
        Text(
            text = stringResource(R.string.cameras_header),
            color = TextSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        )
        HorizontalDivider(color = DividerColor)

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(cameras, key = { it.id }) { camera ->
                CameraItem(
                    camera = camera,
                    isSelected = camera.id == selectedCamera?.id,
                    onClick = { onSelectCamera(camera) },
                )
            }
        }

        HorizontalDivider(color = DividerColor)
        TextButton(
            onClick = onAddCamera,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = stringResource(R.string.cd_add_camera),
                tint = AccentColor,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(text = stringResource(R.string.add_camera), color = AccentColor, fontSize = 11.sp)
        }
    }
}

@Composable
private fun CameraItem(
    camera: Camera,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isSelected) SelectedItemBg else SidebarBg)
            .clickable { onClick() }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(20.dp)
                .background(if (isSelected) AccentColor else SidebarBg),
        )
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.Default.Videocam,
            contentDescription = stringResource(R.string.cd_camera_icon),
            tint = if (isSelected) AccentColor else TextSecondary,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = camera.label,
            color = if (isSelected) TextPrimary else TextSecondary,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
        )
    }
}
