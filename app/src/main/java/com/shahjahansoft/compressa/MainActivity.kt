package com.shahjahansoft.compressa

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import com.shahjahansoft.compressa.ui.CompressorScreen
import com.shahjahansoft.compressa.ui.CompressorViewModel
import com.shahjahansoft.compressa.ui.theme.COMPRESSATheme

class MainActivity : ComponentActivity() {

    private val viewModel: CompressorViewModel by viewModels()

    private val selectFolderLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            viewModel.onFolderSelected(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            COMPRESSATheme {
                CompressorScreen(
                    viewModel = viewModel,
                    onSelectFolderClick = {
                        selectFolderLauncher.launch(null)
                    }
                )
            }
        }
    }
}
