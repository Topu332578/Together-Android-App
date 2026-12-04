
<?php
include 'db.php';
$phone = $_GET['phone'] ?? '';
$phoneSafe = $conn->real_escape_string($phone);

$sql = "SELECT u.first_name, u.last_name, l.latitude, l.longitude, l.is_sharing, l.updated_at 
        FROM live_locations l 
        JOIN users u ON l.phone = u.phone 
        WHERE l.phone = '$phoneSafe'";
$result = $conn->query($sql);
?>
<!DOCTYPE html>
<html>
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <meta http-equiv="refresh" content="30"> <!-- প্রতি ৩০ সেকেন্ড পরপর অটো রিফ্রেশ হবে -->
    <title>Together - Live Location Tracking</title>
    <style>
        body { font-family: Arial, sans-serif; background: #f4f6f9; text-align: center; padding: 30px 15px; }
        .card { background: white; max-width: 420px; margin: auto; padding: 25px; border-radius: 16px; box-shadow: 0 4px 15px rgba(0,0,0,0.1); }
        .btn { display: inline-block; background: #2E7D32; color: white; padding: 14px 22px; text-decoration: none; border-radius: 10px; font-weight: bold; margin-top: 15px; font-size: 16px; }
        .badge-live { background: #E8F5E9; color: #2E7D32; padding: 6px 12px; border-radius: 20px; font-weight: bold; display: inline-block; }
        .badge-stop { background: #FFEBEE; color: #C62828; padding: 6px 12px; border-radius: 20px; font-weight: bold; display: inline-block; }
    </style>
</head>
<body>
<div class="card">
    <h2>📍 Together Live Tracking</h2>
    <?php if ($result && $result->num_rows > 0): 
        $row = $result->fetch_assoc();
        $name = htmlspecialchars($row['first_name'] . ' ' . $row['last_name']);
        $lat = $row['latitude'];
        $lng = $row['longitude'];
        $mapsUrl = "https://www.google.com/maps?q={$lat},{$lng}";
    ?>
        <h3>👤 <?php echo $name; ?></h3>
        <?php if ($row['is_sharing'] == 1): ?>
            <div class="badge-live">🟢 Live Sharing Active</div>
            <p style="color:#555; margin-top:15px;">Last Updated:<br><b><?php echo $row['updated_at']; ?></b></p>
            <a class="btn" href="<?php echo $mapsUrl; ?>" target="_blank">🗺️ Open Live Location in Google Maps</a>
        <?php else: ?>
            <div class="badge-stop">🔴 Location Sharing Stopped</div>
            <p style="color:#555; margin-top:15px;">Last Known Location Time:<br><b><?php echo $row['updated_at']; ?></b></p>
            <a class="btn" style="background:#757575;" href="<?php echo $mapsUrl; ?>" target="_blank">🗺️ View Last Location on Map</a>
        <?php endif; ?>
    <?php else: ?>
        <p style="color:#C62828;">No live location data found for this user.</p>
    <?php endif; ?>
</div>
</body>
</html>